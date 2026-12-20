# License and commercial-use notes

**Checked:** 2026-12-20  
**Repository file:** `/LICENSE`

## Confirmed license

This repository contains the full **GNU Affero General Public License, version 3 (AGPL-3.0)**. It is not merely “GPL.” The Affero network-use provision is especially important for a hosted product.

The repository is a public fork of `shridarpatil/whatomate`. The module path, release configuration, documentation links and image names still identify the upstream project. Preserve the existing `LICENSE`, copyright/author attribution and third-party notices.

## What this means for selling the product

AGPL software may be used commercially. You may charge for:

- managed hosting;
- installation and upgrades;
- support and service levels;
- training and workflow design;
- integrations and migration;
- dedicated infrastructure;
- access to a hosted service.

For a modified version used over a network, users interacting with it must be offered access to the corresponding source code for the version running for them, as required by AGPL section 13. Distribution of binaries/images also carries source, notice and license obligations.

A practical compliant hosted-service model should:

1. keep `LICENSE` and notices;
2. provide a visible **Source code** link in the app and documentation;
3. publish the exact source for each deployed release, including build/install scripts needed for corresponding source;
4. tag releases so a customer can match a running version to source;
5. provide modification notices and preserve upstream attribution;
6. maintain a third-party dependency/license inventory and SBOM;
7. avoid implying endorsement by the upstream author or Meta/WhatsApp.

## What AGPL does not automatically grant

The software license does not necessarily grant rights to:

- the Whatomate name, logo or other trademarks;
- Meta or WhatsApp names/logos beyond applicable brand rules;
- upstream commercial support;
- third-party services, models, fonts, sounds or content under separate terms.

Choose a distinct product brand or get explicit permission. Keep an attribution page for Whatomate and its upstream author.

## Proprietary-product options

If source disclosure for hosted modifications conflicts with the intended business model:

1. ask all relevant copyright holders whether a commercial license is available;
2. keep proprietary systems clearly separate and communicate with the AGPL application over a boundary reviewed by counsel; or
3. fund an independent implementation without copying protected code.

Do not assume that a separate microservice automatically avoids AGPL obligations. Architecture is not a substitute for legal advice.

## Reference-repository caution

The reviewed references use mixed licenses:

- Chatwoot community code: MIT, with a separately licensed enterprise area.
- n8n: Sustainable Use License plus enterprise restrictions.
- Typebot: current repository license file is FSL-1.1-Apache-2.0 and restricts competing use; README text/badge is inconsistent.
- Evolution API: Apache text with additional branding/usage-notice conditions.
- Botpress repository packages: MIT, but do not assume all hosted product code is included.
- OpenBSP API: Unlicense at the checked revision.
- WPPConnect: LGPL-3.0-or-later.
- whatsmeow: MPL-2.0.
- Baileys: README states MIT; GitHub’s license endpoint did not return a license file during the check.
- whatsapp-web.js: Apache-2.0.

They are being used only as product/design references. No source was copied. Before adding any code or dependency, record its exact version, license file, notices and compatibility with AGPL-3.0.

## Required release checklist

- [ ] `LICENSE` unchanged and included in source/binary/image distributions
- [ ] upstream attribution retained
- [ ] in-app source link points to the exact deployed release
- [ ] release tag and image digest displayed in About
- [ ] corresponding source and build scripts are available
- [ ] third-party notices and SBOM generated
- [ ] product name/logo cleared separately
- [ ] Meta/WhatsApp brand use reviewed
- [ ] privacy, terms, acceptable-use and subprocessor documents published
- [ ] counsel reviews the hosted-service and any proprietary components

This document is an engineering/commercial planning note, not legal advice.
