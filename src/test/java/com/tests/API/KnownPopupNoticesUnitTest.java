package com.tests.API;

import com.gsl.popup.KnownPopupNotice;
import org.testng.Assert;
import org.testng.annotations.Test;

/** The known-notice list matches on message text only, case-insensitively, and ignores everything not listed. */
public class KnownPopupNoticesUnitTest {

    @Test
    public void matchesTheSoftwareUpdateNoticeWhateverTheCaseOrSurroundingText() {
        Assert.assertEquals(KnownPopupNotice.match("You have not updated the software for more than 3 months. It is recommended to check."),
                KnownPopupNotice.SOFTWARE_UPDATE);
        Assert.assertEquals(KnownPopupNotice.match("YOU HAVE NOT UPDATED THE SOFTWARE FOR MORE THAN 3 MONTHS"),
                KnownPopupNotice.SOFTWARE_UPDATE);
    }

    @Test
    public void ignoresUnknownBlankAndNullMessages() {
        Assert.assertNull(KnownPopupNotice.match("Session has expired, Please login again."));
        Assert.assertNull(KnownPopupNotice.match(""));
        Assert.assertNull(KnownPopupNotice.match(null));
    }
}
