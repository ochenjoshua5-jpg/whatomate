package handlers_test

import (
	"encoding/json"
	"testing"

	"github.com/shridarpatil/whatomate/internal/models"
	"github.com/shridarpatil/whatomate/test/testutil"
	"github.com/stretchr/testify/assert"
	"github.com/stretchr/testify/require"
	"github.com/valyala/fasthttp"
)

func TestApp_FirstRunSetup(t *testing.T) {
	app := newTestApp(t)
	// Handler tests share one database. This non-parallel test needs a true
	// first-run state and leaves the database clean before parallel tests start.
	testutil.ResetTestDB(t, app.DB)
	t.Cleanup(func() { testutil.ResetTestDB(t, app.DB) })

	statusReq := testutil.NewRequest(t)
	require.NoError(t, app.SetupStatus(statusReq))
	var status struct {
		Data struct {
			SetupRequired bool `json:"setup_required"`
		} `json:"data"`
	}
	require.NoError(t, json.Unmarshal(testutil.GetResponseBody(statusReq), &status))
	assert.True(t, status.Data.SetupRequired)

	setupReq := testutil.NewJSONRequest(t, map[string]string{
		"business_name": "Amina's Shop",
		"full_name":     "Amina N.",
		"email":         "owner@example.com",
		"password":      "a-unique-password-123",
	})
	require.NoError(t, app.CompleteSetup(setupReq))
	assert.Equal(t, fasthttp.StatusOK, testutil.GetResponseStatusCode(setupReq))
	assert.NotEmpty(t, testutil.GetResponseCookie(setupReq, "whm_access"))

	var users int64
	require.NoError(t, app.DB.Model(&models.User{}).Count(&users).Error)
	assert.Equal(t, int64(1), users)
	var owner models.User
	require.NoError(t, app.DB.Preload("Role").First(&owner).Error)
	assert.True(t, owner.IsSuperAdmin)
	assert.Equal(t, "admin", owner.Role.Name)

	var org models.Organization
	require.NoError(t, app.DB.First(&org).Error)
	assert.Equal(t, "Amina's Shop", org.Name)

	secondReq := testutil.NewJSONRequest(t, map[string]string{
		"business_name": "Other Shop",
		"full_name":     "Other Owner",
		"email":         "other@example.com",
		"password":      "another-password-123",
	})
	require.NoError(t, app.CompleteSetup(secondReq))
	testutil.AssertErrorResponse(t, secondReq, fasthttp.StatusConflict, "already set up")
}

func TestApp_FirstRunSetupRejectsWeakPassword(t *testing.T) {
	app := newTestApp(t)
	req := testutil.NewJSONRequest(t, map[string]string{
		"business_name": "Amina's Shop",
		"full_name":     "Amina N.",
		"email":         "owner@example.com",
		"password":      "short",
	})
	require.NoError(t, app.CompleteSetup(req))
	testutil.AssertErrorResponse(t, req, fasthttp.StatusBadRequest, "at least 12")
}
