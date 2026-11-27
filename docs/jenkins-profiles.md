# Jenkins profiles — mandatory & regression (AR / AP / GV)

One build = one browser. For all three browsers run the job three times with
`ENV_NAME=clone-staging` and `BROWSER=chrome`, `firefox`, `edge`.

| Job (name must contain) | Default `MAVEN_PROFILE` |
|---|---|
| `AR-MANDATORY` / `AP-MANDATORY` / `GV-MANDATORY` (e.g. `SeleniumFramework-AR-Mandatory-Staging`) | `ar-mandatory` / `ap-mandatory` / `gv-mandatory` |
| `SeleniumFramework-AR-Regression-P1` | `ar-regression-phase1` |
| `SeleniumFramework-AR-Regression-P2` | `ar-regression-phase2` |
| `SeleniumFramework-AR-Regression-P3` | `ar-regression-phase3` |
| `SeleniumFramework-AP-Regression-P1` | `ap-regression-phase1` |
| `SeleniumFramework-AP-Regression-P2` | `ap-regression-phase2` |
| `SeleniumFramework-AP-Regression-P3` | `ap-regression-phase3` |
| `SeleniumFramework-GV-Regression-P1` | `regression-generalvoucher-phase1` |
| `SeleniumFramework-GV-Regression-P2` | `regression-generalvoucher-phase2` |
| `SeleniumFramework-GV-Regression-P3` | `regression-generalvoucher-phase3` |
| `SeleniumFramework-AR-UI-Validation` | `ar-ui` |
| `SeleniumFramework-AP-UI-Validation` | `ap-ui` |
| `SeleniumFramework-GV-UI-Validation` | `gv-ui` |
| `SeleniumFramework-Vendor-Create` | `vendor-create` |
| `SeleniumFramework-Customer-Create` | `customer-create` |
| `SeleniumFramework-Channel-Create` | `channel-create` |
| `SeleniumFramework-SubLedger-Other` | `subledger-other-create` |
| `SeleniumFramework-SubLedger-Employee` | `subledger-employee-create` |
| `SeleniumFramework-SubLedger-Master-All` | `subledger-master-all` |
| `SeleniumFramework-AR-API` / `-GV-API` / `-List-Verify` | `ar-api` / `gv-api` / `list-verify` |

Adding a profile or job for a new test: see Step 9a of `docs/ai/NEW_TEST_FROM_SCRATCH_GUIDE.md` and the gap list in `docs/execution/JENKINS_PIPELINE_GUIDE.md`.

Use `MAVEN_PROFILE` to override per build. The allowed list lives in
`allowedProfiles()` in the `Jenkinsfile`; keep it in sync with the profile ids in `pom.xml`.

Suites: `testng-regression-arvoucher-phase{1,2,3}.xml` (AR only), `testng-regression-apvoucher-phase{1,2,3}.xml`,
`testng-regression-generalvoucher-phase{1,2,3}.xml`.

Local run: `mvn clean test -Par-regression-phase1 -Denv=clone-staging -Dbrowser=firefox`

## Source repo, credentials and report output
- Every job: Pipeline script from SCM → Git, URL `https://github.com/aranib-bit/GinesysAutomation.git`,
  branch `*/GinesysAutomation`, Credentials = the shared Jenkins credential `gsl-github-ginesys`
  (kind *Username with password*, Global scope; password = a read-only fine-grained GitHub token for that repo).
  Team members run builds through their Jenkins permissions and need no GitHub access.
- Each build runs in its own folder `<GINESYS_HOME>\<env>\<job>` (checkout, `target\`, and
  `reports\runs\<runId>\...` all live there; env = staging, clone-staging, feature-01..08, qaprod). Set the Jenkins
  global environment variable `GINESYS_HOME` (Manage Jenkins → System → Environment variables), e.g.
  `D:\GinesysAutomation`; the Jenkins service account must be able to write there. If `GINESYS_HOME` is unset the
  relative folder `GinesysAutomation\<env>\<job>` under Jenkins' own workspace root is used. No drive letter is
  written in the Jenkinsfile.
- `DOCKER_EXE` / `DOCKER_CONFIG` can be overridden with Jenkins global environment variables of the same name;
  the Jenkinsfile only carries fallback defaults.

## qaprod (no database)
`ENV_NAME=qaprod` has `db.available=no` and `testdata.source=API`: no database connection is ever attempted
(`DatabaseManager` refuses), and DB-derived validation is replaced by API/audit validation
(`validation.nodb.mode=API`, or `SKIP`). Profiles whose data sources or validators still need the database
(the `*-mandatory` / `*-regression-*` DB-mode suites) fail fast with "DB disabled by config" until the API
data sources and validators of the DB-optional plan are in place; run only UI/API-capable profiles there.
`api.tenant.active` in `env/qaprod/api.properties` must be filled in (it is `CHANGE_ME` on purpose) and
`env/qaprod/data/UsersList.xlsx` must hold the real qaprod users.
