package com.gsl.api.core;

import com.gsl.api.client.ApVoucherApiClient;
import com.gsl.api.client.ArVoucherApiClient;
import com.gsl.api.client.CustomerApiClient;
import com.gsl.api.client.DcApiClient;
import com.gsl.api.client.DocumentAdjustmentApiClient;
import com.gsl.api.client.GeneralVoucherApiClient;
import com.gsl.api.client.GrcApiClient;
import com.gsl.api.client.ItemApiClient;
import com.gsl.api.client.LedgerApiClient;
import com.gsl.api.client.VendorApiClient;
import com.gsl.api.client.ServiceInvoiceAdhocApiClient;
import com.gsl.api.client.SubLedgerOthersApiClient;
import com.gsl.api.client.TransferOutApiClient;
import com.gsl.config.ConfigFactory;
import com.gsl.enums.ApiPlatform;
import com.gsl.testdata.UserCredential;
import com.gsl.testdata.UserPool;
import com.gsl.testdata.UserType;
import io.restassured.specification.RequestSpecification;

/**
 * Builds an {@link ApiSessionBundle} for a given {@link ApiPlatform} — selects the right
 * {@link ApiAuthStrategy}, authenticates, and instantiates the five flow clients against the
 * resulting spec. {@code K6BULK} is never built here — it's a one-shot subprocess call, not a
 * session (see {@code K6ProcessBulkDataProvisioner}).
 */
public final class ApiSessionFactory {

    private ApiSessionFactory() {}

    /**
     * Acquires a fresh WEBAPI credential from UserPool ({@link UserPool#acquireForWebApi}: a user listed
     * {@code [WEBAPI]} or {@code [UI, WEBAPI]} in UsersList.xlsx, else - for workbooks without the usertype
     * column - a UI user as before) and builds a WEBAPI session. A {@code [UI, WEBAPI]} user is one shared
     * login, so it is never held by a browser test at the same time. The session releases this credential
     * back to UserPool on logout() since it self-acquired it.
     *
     * <p>Uses the framework's normal pool-acquire timeout (same as every other caller —
     * {@code pool.acquire.timeout.seconds}, 600s default) rather than a short backfill-specific
     * one: a short timeout risks aborting a legitimate backfill under transient contention right
     * when the data actually needs to be created, which is worse than waiting. Deadlock
     * prevention is handled proactively instead, at suite start — see
     * {@code SuiteDataLoader.validateUserPoolAgainstThreadCount()}'s headroom check.
     */
    public static ApiSessionBundle createForWebApi() {
        ApiSessionBundle borrowed = borrowBrowserSession();
        if (borrowed != null) return borrowed;
        UserCredential uiUser = UserPool.acquireForWebApi("ApiSessionFactory.createForWebApi");
        try {
            return createForWebApi(uiUser, true);
        } catch (RuntimeException loginFailed) {
            // The bundle that would have released this user on logout never came into existence — without this the pool slot leaks.
            UserPool.releaseSet1User(uiUser);
            throw loginFailed;
        }
    }

    /**
     * Builds a WEBAPI session on the tokens the calling test's own browser login returned
     * ({@link SessionTokens}, see {@code backfill.auth.mode}), or returns {@code null} when the second-user path
     * applies. No login happens, so no pooled user is taken, no code-012 "KillUser" is needed, and the data is
     * created as the very user the test runs (and resolves its sites) as. {@code logout()} on the result is a no-op:
     * the browser still owns that server-side session.
     */
    private static ApiSessionBundle borrowBrowserSession() {
        String mode = ConfigFactory.getApiConfig().backfillAuthMode().trim().toUpperCase();
        if (mode.equals("SECOND_USER")) return null;
        SessionTokens.Captured tokens = SessionTokens.forCurrentThread();
        if (tokens == null) {
            if (mode.equals("SESSION_TOKENS")) {
                throw new IllegalStateException("backfill.auth.mode=SESSION_TOKENS but no WEBAPI tokens were captured from "
                        + "the calling thread's browser login (no browser bound, a non-CDP browser, or an SSO login).");
            }
            return null;
        }
        var cfg = ConfigFactory.getApiConfig();
        AuthResult auth = WebApiTokenAuthStrategy.authResultFor(cfg.webApiBaseUri() + cfg.webApiApiPrefix(),
                WebApiLoginResult.builder().authorizationToken(tokens.authorizationToken())
                        .ginesysAuthToken(tokens.ginesysAuthToken()).userId(tokens.userId()).sessionId(null).build());
        com.gsl.reports.ReportLogger.session("[ApiSessionFactory] Reusing the browser session's WEBAPI tokens (userId={}) - no second user, no login.",
                tokens.userId());
        return build(ApiPlatform.WEBAPI, auth, com.gsl.driver.DriverManager.getCurrentUser(), false, true);
    }

    /** Builds a WEBAPI session using an already-acquired credential (e.g. one APITest already holds). Caller retains release ownership. */
    public static ApiSessionBundle createForWebApi(UserCredential credential) {
        return createForWebApi(credential, false);
    }

    private static ApiSessionBundle createForWebApi(UserCredential credential, boolean releaseOnLogout) {
        // Flow-client endpoints (ItemMaster/Create, ServiceInvoice/GetOwnerSiteOtherDetails, ...)
        // live under {webApiBaseUri}{webApiApiPrefix} — confirmed against k6's own
        // flows/serviceInvoiceAdhoc.js + lib/config.js, which build every such call as
        // {baseUrl}{apiPrefix}/... Login itself is a separate, un-prefixed path (webApiLoginPath,
        // handled inside WebApiTokenAuthStrategy/WebApiSessionClient), so only the spec the flow
        // clients end up using needs the prefix baked in here.
        var cfg = ConfigFactory.getApiConfig();
        AuthResult auth = strategyFor(credential)
                .authenticate(cfg.webApiBaseUri() + cfg.webApiApiPrefix(), credential);
        return build(ApiPlatform.WEBAPI, auth, credential, releaseOnLogout, false);
    }

    /** The WEBAPI login for this user: the application's own ({@code ERP}) or the single-sign-on one ({@code SSO}); an SSO user is never logged in the ERP way. */
    public static ApiAuthStrategy strategyFor(UserCredential credential) {
        return credential.loginType() == com.gsl.testdata.LoginType.SSO ? new WebApiSsoAuthStrategy() : new WebApiTokenAuthStrategy();
    }

    /** Builds a PUBLICAPI session — OAuth2 client-credentials, no UserPool involvement. */
    public static ApiSessionBundle createForPublicApi() {
        AuthResult auth = new PublicApiOAuth2Strategy()
                .authenticate(ConfigFactory.getApiConfig().publicApiBaseUri(), null);
        return build(ApiPlatform.PUBLICAPI, auth, null, false, false);
    }

    /** Dispatches to the right builder for any switchable platform (WEBAPI or PUBLICAPI; not K6BULK). */
    public static ApiSessionBundle create(ApiPlatform platform) {
        return switch (platform) {
            case WEBAPI -> createForWebApi();
            case PUBLICAPI -> createForPublicApi();
            case K6BULK -> throw new IllegalArgumentException(
                    "K6BULK is a one-shot backfill mechanism, not a session — never call ApiSessionFactory.create(K6BULK)");
        };
    }

    /**
     * Self-acquires a fresh WEBAPI session (same {@link #createForWebApi()} self-acquire every
     * {@code BackfillStrategy} already uses — a UserPool credential UNRELATED to whatever UI user
     * a calling thread's browser may already be logged in as), runs {@code action} against it, and
     * always logs it out afterward so the credential is released and no server-side session leaks.
     *
     * <p>Exists specifically for a UI test class ({@code WebTest}, not {@code MultiContextTest})
     * that needs exactly one or two throwaway API calls mid-test — {@code WebTest} never calls
     * {@link ApiSessionManager#unloadAllContexts()} in tearDown, so caching a session there via
     * {@code ApiSessionManager.setSession(...)} would leak the held credential forever. Reusing the
     * UI's OWN logged-in credential instead of self-acquiring a separate one is NOT safe either —
     * {@code WebApiSessionClient.login()}'s code-012 ("already logged in elsewhere") handler kills
     * the OTHER session (here, the UI browser's own) to force the new login through. Self-acquiring
     * a distinct credential avoids both problems at once.
     */
    public static <T> T withWebApiSession(java.util.function.Function<ApiSessionBundle, T> action) {
        ApiSessionBundle session = create(ApiPlatform.WEBAPI);
        try {
            return action.apply(session);
        } finally {
            session.logout();
        }
    }

    /** Assembles the {@link ApiSessionBundle} common to both platforms — auth result, credential-release flag, and all ten flow clients built against {@code auth}'s spec. */
    private static ApiSessionBundle build(ApiPlatform platform, AuthResult auth,
                                           UserCredential credential, boolean releaseOnLogout, boolean borrowedSession) {
        RequestSpecification spec = auth.getSpec();
        if (platform == ApiPlatform.WEBAPI && !borrowedSession) {
            LiveApiSessions.register(auth.getUserId(), spec);   // removed again by ApiSessionBundle.logout()
        }
        if (platform == ApiPlatform.WEBAPI && credential != null) {
            // Records where this session's token came from, for the report's User Pool Status table and its "User:" chip.
            boolean fromUi = borrowedSession;
            com.gsl.testdata.UserTokenModes.register(credential.username(),
                    fromUi ? com.gsl.testdata.UserTokenModes.UI_LOGIN_REUSED : com.gsl.testdata.UserTokenModes.API_LOGIN_NEW);
            if (com.gsl.reports.ExtentManager.hasTest() && !fromUi) {
                com.gsl.reports.ExtentManager.getExtentTest().assignCategory("User: " + credential.username());
            }
            com.gsl.reports.ReportLogger.api("WEBAPI session for user '{}': token {}", credential.username(),
                    fromUi ? "generated by the UI login, reused (no second login)"
                           : "generated by an API login (Create Token), new");
        }
        return ApiSessionBundle.builder()
                .platform(platform)
                .baseSpec(spec)
                .userId(auth.getUserId())
                .sessionId(auth.getSessionId())
                .credential(credential)
                .releaseCredentialOnLogout(releaseOnLogout)
                .borrowedSession(borrowedSession)
                .itemApiClient(new ItemApiClient(spec))
                .grcApiClient(new GrcApiClient(spec))
                .dcApiClient(new DcApiClient(spec))
                .transferOutApiClient(new TransferOutApiClient(spec))
                .serviceInvoiceAdhocApiClient(new ServiceInvoiceAdhocApiClient(spec))
                .arVoucherApiClient(new ArVoucherApiClient(spec))
                .apVoucherApiClient(new ApVoucherApiClient(spec))
                .ledgerApiClient(new LedgerApiClient(spec))
                .vendorApiClient(new VendorApiClient(spec))
                .tdsMasterApiClient(new com.gsl.api.client.TdsMasterApiClient(spec))
                .customerApiClient(new CustomerApiClient(spec))
                .subLedgerOthersApiClient(new SubLedgerOthersApiClient(spec))
                .generalVoucherApiClient(new GeneralVoucherApiClient(spec))
                .auditLogApiClient(new com.gsl.api.client.AuditLogApiClient(spec))
                .documentAdjustmentApiClient(new DocumentAdjustmentApiClient(spec))
                .build();
    }
}
