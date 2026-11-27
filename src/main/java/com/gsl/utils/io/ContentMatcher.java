package com.gsl.utils.io;

import java.util.ArrayList;
import java.util.List;

/**
 * Matches what was FOUND (one SHA-256 per stored item, in storage order) against what was UPLOADED (one SHA-256 per file): every stored item must
 * hold exactly one upload's content and every upload must be found exactly once. Generic; knows nothing about attachments.
 */
public final class ContentMatcher {

    private ContentMatcher() {}

    /** @param ok true when stored and uploaded contents correspond one to one; {@code detail} says which stored item holds which upload. */
    public record Match(boolean ok, String detail) {}

    public static Match match(List<String> storedSha256, List<String> uploadedSha256) {
        List<String> unclaimed = new ArrayList<>(uploadedSha256);
        StringBuilder detail = new StringBuilder();
        boolean ok = storedSha256.size() == uploadedSha256.size();
        for (int i = 0; i < storedSha256.size(); i++) {
            int idx = unclaimed.indexOf(storedSha256.get(i));
            if (idx < 0) {
                ok = false;
                int known = uploadedSha256.indexOf(storedSha256.get(i));
                detail.append("stored #").append(i).append(known >= 0 ? " duplicates upload #" + known + " (that upload was already matched)" : " holds NO uploaded content").append("; ");
            } else {
                int upload = uploadedSha256.indexOf(unclaimed.get(idx));
                detail.append("stored #").append(i).append(" = upload #").append(upload).append("; ");
                unclaimed.remove(idx);
            }
        }
        for (String missing : unclaimed) {
            detail.append("upload #").append(uploadedSha256.indexOf(missing)).append(" was not found in storage; ");
        }
        if (storedSha256.size() != uploadedSha256.size()) {
            detail.append("stored ").append(storedSha256.size()).append(" item(s) but ").append(uploadedSha256.size()).append(" were uploaded; ");
        }
        return new Match(ok, detail.toString().trim());
    }
}
