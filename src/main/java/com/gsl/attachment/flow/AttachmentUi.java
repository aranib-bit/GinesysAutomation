package com.gsl.attachment.flow;

import java.nio.file.Path;
import java.util.List;

/** What the workflow needs from a document's attachment UI (implemented by AttachmentPanel). */
public interface AttachmentUi {

    void uploadFile(Path file);

    /** Names of all attachments currently listed for the open document. */
    List<String> listAttachmentNames();

    /** Triggers a download and returns the completed local file. */
    Path downloadAttachment(String fileName);

    void deleteAttachment(String fileName);
}
