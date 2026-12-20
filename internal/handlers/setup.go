package handlers

import (
	"net/mail"
	"strings"
	"unicode/utf8"

	"github.com/google/uuid"
	"github.com/shridarpatil/whatomate/internal/database"
	"github.com/shridarpatil/whatomate/internal/models"
	"github.com/valyala/fasthttp"
	"github.com/zerodha/fastglue"
	"golang.org/x/crypto/bcrypt"
)

// SetupStatus reports only whether an owner must be created. It deliberately
// returns no user, email, or organization information.
func (a *App) SetupStatus(r *fastglue.Request) error {
	var count int64
	if err := a.DB.Unscoped().Model(&models.User{}).Count(&count).Error; err != nil {
		a.Log.Error("Failed to check setup status", "error", err)
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not check setup status", nil, "")
	}
	return r.SendEnvelope(map[string]bool{"setup_required": count == 0})
}

type firstRunSetupRequest struct {
	BusinessName string `json:"business_name"`
	FullName     string `json:"full_name"`
	Email        string `json:"email"`
	Password     string `json:"password"`
}

// CompleteSetup creates the first organization and owner. The transaction is
// guarded by a PostgreSQL advisory lock so two concurrent requests cannot both
// claim a new installation.
func (a *App) CompleteSetup(r *fastglue.Request) error {
	var req firstRunSetupRequest
	if err := r.Decode(&req, "json"); err != nil {
		return r.SendErrorEnvelope(fasthttp.StatusBadRequest, "Please check the form and try again", nil, "")
	}

	req.BusinessName = strings.TrimSpace(req.BusinessName)
	req.FullName = strings.TrimSpace(req.FullName)
	req.Email = strings.ToLower(strings.TrimSpace(req.Email))
	if utf8.RuneCountInString(req.BusinessName) < 2 || utf8.RuneCountInString(req.BusinessName) > 120 {
		return r.SendErrorEnvelope(fasthttp.StatusBadRequest, "Business name must be between 2 and 120 characters", nil, "")
	}
	if utf8.RuneCountInString(req.FullName) < 2 || utf8.RuneCountInString(req.FullName) > 120 {
		return r.SendErrorEnvelope(fasthttp.StatusBadRequest, "Your name must be between 2 and 120 characters", nil, "")
	}
	address, err := mail.ParseAddress(req.Email)
	if err != nil || !strings.EqualFold(address.Address, req.Email) {
		return r.SendErrorEnvelope(fasthttp.StatusBadRequest, "Enter a valid email address", nil, "")
	}
	if utf8.RuneCountInString(req.Password) < 12 {
		return r.SendErrorEnvelope(fasthttp.StatusBadRequest, "Password must be at least 12 characters", nil, "")
	}
	if utf8.RuneCountInString(req.Password) > 200 {
		return r.SendErrorEnvelope(fasthttp.StatusBadRequest, "Password is too long", nil, "")
	}

	passwordHash, err := bcrypt.GenerateFromPassword([]byte(req.Password), bcrypt.DefaultCost)
	if err != nil {
		a.Log.Error("Failed to hash first owner password", "error", err)
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not create the owner account", nil, "")
	}

	tx := a.DB.Begin()
	if tx.Error != nil {
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not start setup", nil, "")
	}
	defer func() {
		if recovered := recover(); recovered != nil {
			tx.Rollback()
			panic(recovered)
		}
	}()

	// Transaction-scoped and automatically released on commit/rollback.
	if tx.Dialector.Name() == "postgres" {
		if err := tx.Exec("SELECT pg_advisory_xact_lock(?)", int64(0x574841544f)).Error; err != nil {
			tx.Rollback()
			return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not lock setup", nil, "")
		}
	}

	var existingUsers int64
	if err := tx.Unscoped().Model(&models.User{}).Count(&existingUsers).Error; err != nil {
		tx.Rollback()
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not check setup", nil, "")
	}
	if existingUsers > 0 {
		tx.Rollback()
		return r.SendErrorEnvelope(fasthttp.StatusConflict, "This installation is already set up. Sign in instead.", nil, "")
	}

	if err := database.SeedPermissionsAndRoles(tx); err != nil {
		tx.Rollback()
		a.Log.Error("Failed to seed setup permissions", "error", err)
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not prepare account permissions", nil, "")
	}

	org := models.Organization{
		BaseModel: models.BaseModel{ID: uuid.New()},
		Name:      req.BusinessName,
		Slug:      generateSlug(req.BusinessName),
		Settings: models.JSONB{
			"onboarding_completed": false,
			"onboarding_step":      "connect_whatsapp",
		},
	}
	if err := tx.Create(&org).Error; err != nil {
		tx.Rollback()
		a.Log.Error("Failed to create setup organization", "error", err)
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not create the business", nil, "")
	}
	if err := database.SeedSystemRolesForOrg(tx, org.ID); err != nil {
		tx.Rollback()
		a.Log.Error("Failed to seed setup roles", "error", err)
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not prepare account roles", nil, "")
	}

	var adminRole models.CustomRole
	if err := tx.Where("organization_id = ? AND name = ? AND is_system = ?", org.ID, "admin", true).First(&adminRole).Error; err != nil {
		tx.Rollback()
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not prepare the owner role", nil, "")
	}

	owner := models.User{
		BaseModel:      models.BaseModel{ID: uuid.New()},
		OrganizationID: org.ID,
		Email:          req.Email,
		PasswordHash:   string(passwordHash),
		FullName:       req.FullName,
		RoleID:         &adminRole.ID,
		Settings:       models.JSONB{},
		IsActive:       true,
		IsAvailable:    true,
		IsSuperAdmin:   true,
	}
	if err := tx.Create(&owner).Error; err != nil {
		tx.Rollback()
		a.Log.Error("Failed to create first owner", "error", err)
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not create the owner account", nil, "")
	}

	membership := models.UserOrganization{
		BaseModel:      models.BaseModel{ID: uuid.New()},
		UserID:         owner.ID,
		OrganizationID: org.ID,
		RoleID:         &adminRole.ID,
		IsDefault:      true,
	}
	if err := tx.Create(&membership).Error; err != nil {
		tx.Rollback()
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not create the owner membership", nil, "")
	}

	chatbotSettings := models.ChatbotSettings{OrganizationID: org.ID, IsEnabled: false, SessionTimeoutMins: 30}
	if err := tx.Create(&chatbotSettings).Error; err != nil {
		tx.Rollback()
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not prepare automatic replies", nil, "")
	}
	if err := database.SeedDefaultWidgetsForOrg(tx, org.ID, owner.ID); err != nil {
		tx.Rollback()
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not prepare reports", nil, "")
	}
	if err := tx.Commit().Error; err != nil {
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Could not finish setup", nil, "")
	}

	if err := a.DB.Preload("Role.Permissions").First(&owner, owner.ID).Error; err != nil {
		a.Log.Warn("Owner created but role could not be preloaded", "error", err)
	}
	accessToken, err := a.generateAccessToken(&owner)
	if err != nil {
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Account created. Please sign in.", nil, "")
	}
	refreshToken, err := a.generateRefreshToken(&owner)
	if err != nil {
		return r.SendErrorEnvelope(fasthttp.StatusInternalServerError, "Account created. Please sign in.", nil, "")
	}
	a.setAuthCookies(r, accessToken, refreshToken)

	a.Log.Info("First-run setup completed", "user_id", owner.ID, "org_id", org.ID)
	return r.SendEnvelope(CookieAuthResponse{ExpiresIn: a.Config.JWT.AccessExpiryMins * 60, User: owner})
}
