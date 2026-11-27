package com.gsl.docsim.template;

import com.gsl.docsim.codes.QrCodes;
import com.gsl.docsim.model.DocumentModel;
import com.gsl.docsim.provider.IndianFormat;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/** Renders a {@link DocumentModel} into well-formed XHTML with Thymeleaf (templates under {@code attachment/templates/}). */
public final class HtmlTemplateEngine {

    private static final TemplateEngine ENGINE = build();

    private HtmlTemplateEngine() {}

    private static TemplateEngine build() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver(HtmlTemplateEngine.class.getClassLoader());
        resolver.setPrefix("attachment/templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        resolver.setCacheable(true);
        TemplateEngine engine = new TemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }

    public static String render(DocumentModel model, boolean withQr) {
        return render(model, withQr, false);
    }

    public static String render(DocumentModel model, boolean withQr, boolean withBarcode) {
        return render(model, new RenderOptions(withQr, withBarcode, false, false, "A4", 0));
    }

    public static String render(DocumentModel model, RenderOptions o) {
        boolean withQr = o.qr();
        boolean withBarcode = o.barcode();
        Context ctx = new Context();
        ctx.setVariable("logo", o.logo() ? com.gsl.docsim.assets.Assets.logoDataUri(model.getIssuer().getName(), o.seed()) : null);
        ctx.setVariable("signature", o.signature() ? com.gsl.docsim.assets.Assets.signatureDataUri(o.seed()) : null);
        ctx.setVariable("barcode", withBarcode ? com.gsl.docsim.codes.Barcodes.dataUri(model.getDocumentNumber(), 360, 60) : null);
        ctx.setVariable("doc", model);
        ctx.setVariable("fmt", new IndianFormat());
        ctx.setVariable("qr", withQr && model.getQrPayload() != null ? QrCodes.dataUri(model.getQrPayload(), 220) : null);
        return ENGINE.process(model.getType().templateName(), ctx).replace("size: A4;", "size: " + o.pageSize() + ";");
    }
}
