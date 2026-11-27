package com.gsl.enums;

/**
 * The surface a test method primarily drives, declared on {@code @FrameworkAnnotation#type()} and selected with
 * {@code -Dfw.type=API,WEB} (comma list or ALL). Unannotated or defaulted methods are {@link #WEB}, which is what every
 * existing UI test is.
 *
 * <ul>
 *   <li>{@link #WEB}    — drives a browser.</li>
 *   <li>{@link #API}    — no browser; talks to WEBAPI or PUBLICAPI (see {@link ApiPlatform}).</li>
 *   <li>{@link #MOBILE} — drives an Appium device.</li>
 *   <li>{@link #MULTI}  — moves between surfaces inside one test ({@code MultiContextTest}).</li>
 * </ul>
 *
 * This is the test's <em>primary</em> surface. A {@link #WEB} test may still call an API for backfill; that does not
 * change its type.
 */
public enum TestType {
    WEB, API, MOBILE, MULTI
}
