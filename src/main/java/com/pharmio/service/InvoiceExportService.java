package com.pharmio.service;

import com.pharmio.model.sales.InvoiceItemView;
import com.pharmio.model.sales.InvoiceSummary;
import com.pharmio.util.SalesFormatUtil;
import javafx.print.PrinterJob;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * Formats, prints, and exports pharmacy invoices (TXT & styled HTML).
 */
public class InvoiceExportService {

    public String buildReceiptText(InvoiceSummary invoice, List<InvoiceItemView> items, BigDecimal cashReceived) {
        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("               NHÀ THUỐC PHARMIO - CẦN THƠ                  \n");
        sb.append("              Better Health. Brighter Life.                 \n");
        sb.append("============================================================\n");
        sb.append(String.format("Mã hóa đơn   : %s%n", invoice.getInvoiceCode()));
        sb.append(String.format("Ngày lập     : %s%n", SalesFormatUtil.formatDateTime(invoice.getInvoiceDate())));
        sb.append(String.format("Dược sĩ      : %s%n", invoice.getStaffName()));
        sb.append(String.format("Khách hàng   : %s%s%n",
                invoice.getCustomerName(),
                invoice.getCustomerPhone().isBlank() ? "" : " (" + invoice.getCustomerPhone() + ")"));
        sb.append(String.format("Thanh toán   : %s%s%n",
                SalesFormatUtil.paymentMethodLabel(invoice.getPaymentMethod()),
                invoice.getTransactionCode().isBlank() ? "" : " • Mã GD: " + invoice.getTransactionCode()));
        sb.append(String.format("Trạng thái   : %s%n", SalesFormatUtil.invoiceStatusLabel(invoice.getStatus())));

        if (invoice.hasPrescription()) {
            sb.append("------------------------------------------------------------\n");
            sb.append("THÔNG TIN ĐƠN THUỐC BÁC SĨ (Rx):\n");
            sb.append(String.format("  Mã đơn thuốc : %s%n", invoice.getPrescriptionCode()));
            sb.append(String.format("  Bác sĩ kê    : %s%n", invoice.getDoctorName()));
            if (!invoice.getClinicName().isBlank()) {
                sb.append(String.format("  Phòng khám   : %s%n", invoice.getClinicName()));
            }
            if (!invoice.getDiagnosis().isBlank()) {
                sb.append(String.format("  Chẩn đoán    : %s%n", invoice.getDiagnosis()));
            }
        }

        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("%-26s %4s %12s %14s%n", "Tên thuốc / Sản phẩm", "SL", "Đơn giá", "Thành tiền"));
        sb.append("------------------------------------------------------------\n");
        for (InvoiceItemView item : items) {
            String name = item.getProductName();
            if (name.length() > 26) {
                name = name.substring(0, 23) + "...";
            }
            sb.append(String.format("%-26s %4d %12s %14s%n",
                    name,
                    item.getQuantity(),
                    SalesFormatUtil.formatVnd(item.getUnitPrice()),
                    SalesFormatUtil.formatVnd(item.getLineTotal())));
            sb.append(String.format("   Lô: %s | ĐVT: %s%s%n",
                    item.getBatchNumber(),
                    item.getUnit(),
                    item.getDosage().isBlank() ? "" : " | Liều: " + item.getDosage()));
        }
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("%-40s %18s%n", "Tạm tính:", SalesFormatUtil.formatVnd(invoice.getSubtotal())));
        sb.append(String.format("%-40s %18s%n", "Giảm giá:", "-" + SalesFormatUtil.formatVnd(invoice.getDiscountAmount())));
        sb.append(String.format("%-40s %18s%n", "TỔNG THANH TOÁN:", SalesFormatUtil.formatVnd(invoice.getTotalAmount())));
        if (cashReceived != null && cashReceived.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal change = cashReceived.subtract(invoice.getTotalAmount());
            if (change.compareTo(BigDecimal.ZERO) < 0) {
                change = BigDecimal.ZERO;
            }
            sb.append(String.format("%-40s %18s%n", "Tiền khách đưa:", SalesFormatUtil.formatVnd(cashReceived)));
            sb.append(String.format("%-40s %18s%n", "Tiền thối lại:", SalesFormatUtil.formatVnd(change)));
        }
        sb.append("============================================================\n");
        sb.append("   Cảm ơn Quý khách! Vui lòng giữ hóa đơn nếu cần đổi trả.  \n");
        sb.append("============================================================\n");
        return sb.toString();
    }

    public String buildReceiptHtml(InvoiceSummary invoice, List<InvoiceItemView> items, BigDecimal cashReceived) {
        StringBuilder rows = new StringBuilder();
        int idx = 1;
        for (InvoiceItemView item : items) {
            rows.append("<tr>")
                    .append("<td>").append(idx++).append("</td>")
                    .append("<td><strong>").append(escapeHtml(item.getProductName())).append("</strong><br/>")
                    .append("<span class='muted'>Mã: ").append(escapeHtml(item.getProductCode()))
                    .append(" • Lô: ").append(escapeHtml(item.getBatchNumber()))
                    .append(item.getDosage().isBlank() ? "" : " • Liều: " + escapeHtml(item.getDosage()))
                    .append("</span></td>")
                    .append("<td class='center'>").append(escapeHtml(item.getUnit())).append("</td>")
                    .append("<td class='center'>").append(item.getQuantity()).append("</td>")
                    .append("<td class='right'>").append(SalesFormatUtil.formatVnd(item.getUnitPrice())).append("</td>")
                    .append("<td class='right'><strong>").append(SalesFormatUtil.formatVnd(item.getLineTotal())).append("</strong></td>")
                    .append("</tr>");
        }

        String rxBlock = "";
        if (invoice.hasPrescription()) {
            rxBlock = """
                    <div class="rx-box">
                        <div class="rx-title">Đơn thuốc bác sĩ (Rx): %s</div>
                        <div>Bác sĩ: <strong>%s</strong> %s %s</div>
                    </div>
                    """.formatted(
                    escapeHtml(invoice.getPrescriptionCode()),
                    escapeHtml(invoice.getDoctorName()),
                    invoice.getClinicName().isBlank() ? "" : "• Cơ sở: " + escapeHtml(invoice.getClinicName()),
                    invoice.getDiagnosis().isBlank() ? "" : "• Chẩn đoán: " + escapeHtml(invoice.getDiagnosis())
            );
        }

        String cashBlock = "";
        if (cashReceived != null && cashReceived.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal change = cashReceived.subtract(invoice.getTotalAmount()).max(BigDecimal.ZERO);
            cashBlock = """
                    <div class="summary-row"><span>Tiền khách đưa:</span><span>%s</span></div>
                    <div class="summary-row"><span>Tiền thối lại:</span><span>%s</span></div>
                    """.formatted(SalesFormatUtil.formatVnd(cashReceived), SalesFormatUtil.formatVnd(change));
        }

        return """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                    <meta charset="UTF-8"/>
                    <title>Hóa đơn %s - PHARMIO</title>
                    <style>
                        body { font-family: 'Segoe UI', sans-serif; background: #F8FAFC; color: #1E293B; margin: 24px; }
                        .invoice { max-width: 780px; margin: 0 auto; background: #FFFFFF; border: 1px solid #E2E8F0; border-radius: 12px; padding: 28px; }
                        .header { display: flex; justify-content: space-between; align-items: flex-start; border-bottom: 2px solid #2563EB; padding-bottom: 16px; margin-bottom: 20px; }
                        .brand { font-size: 24px; font-weight: 800; color: #2563EB; }
                        .muted { color: #64748B; font-size: 12px; }
                        .meta { display: grid; grid-template-columns: 1fr 1fr; gap: 8px 24px; margin-bottom: 16px; font-size: 14px; }
                        .rx-box { background: #FFFBEB; border: 1px solid #FDE68A; border-radius: 8px; padding: 12px 14px; margin-bottom: 16px; font-size: 13px; }
                        .rx-title { font-weight: bold; color: #B45309; margin-bottom: 4px; }
                        table { width: 100%%; border-collapse: collapse; margin-top: 8px; font-size: 13px; }
                        th { background: #EFF6FF; color: #1E293B; padding: 10px 8px; text-align: left; border-bottom: 1px solid #CBD5E1; }
                        td { padding: 10px 8px; border-bottom: 1px solid #E2E8F0; vertical-align: top; }
                        .center { text-align: center; }
                        .right { text-align: right; }
                        .summary { margin-top: 18px; margin-left: auto; width: 320px; font-size: 14px; }
                        .summary-row { display: flex; justify-content: space-between; padding: 5px 0; }
                        .summary-total { font-size: 18px; font-weight: bold; color: #2563EB; border-top: 2px solid #E2E8F0; padding-top: 8px; margin-top: 6px; }
                        .footer { margin-top: 24px; text-align: center; color: #64748B; font-size: 12px; border-top: 1px dashed #CBD5E1; padding-top: 14px; }
                    </style>
                </head>
                <body>
                    <div class="invoice">
                        <div class="header">
                            <div>
                                <div class="brand">PHARMIO PHARMACY</div>
                                <div class="muted">Better Health. Brighter Life. • Cần Thơ, Việt Nam</div>
                            </div>
                            <div class="right">
                                <div style="font-size: 18px; font-weight: 700;">HÓA ĐƠN BÁN THUỐC</div>
                                <div class="muted">Mã HĐ: <strong>%s</strong></div>
                                <div class="muted">Ngày: %s</div>
                            </div>
                        </div>
                        <div class="meta">
                            <div>Khách hàng: <strong>%s</strong></div>
                            <div>Dược sĩ: <strong>%s</strong></div>
                            <div>Điện thoại: <strong>%s</strong></div>
                            <div>Thanh toán: <strong>%s</strong></div>
                        </div>
                        %s
                        <table>
                            <thead>
                                <tr>
                                    <th style="width: 36px;">#</th>
                                    <th>Thuốc / Sản phẩm</th>
                                    <th class="center">ĐVT</th>
                                    <th class="center">SL</th>
                                    <th class="right">Đơn giá</th>
                                    <th class="right">Thành tiền</th>
                                </tr>
                            </thead>
                            <tbody>%s</tbody>
                        </table>
                        <div class="summary">
                            <div class="summary-row"><span>Tạm tính:</span><span>%s</span></div>
                            <div class="summary-row"><span>Giảm giá:</span><span>-%s</span></div>
                            <div class="summary-row summary-total"><span>Tổng thanh toán:</span><span>%s</span></div>
                            %s
                        </div>
                        <div class="footer">
                            Cảm ơn Quý khách đã tin tưởng Nhà thuốc PHARMIO!<br/>
                            Vui lòng giữ lại hóa đơn này khi cần tư vấn dược sĩ hoặc hoàn trả thuốc.
                        </div>
                    </div>
                </body>
                </html>
                """.formatted(
                escapeHtml(invoice.getInvoiceCode()),
                escapeHtml(invoice.getInvoiceCode()),
                SalesFormatUtil.formatDateTime(invoice.getInvoiceDate()),
                escapeHtml(invoice.getCustomerName()),
                escapeHtml(invoice.getStaffName()),
                invoice.getCustomerPhone().isBlank() ? "—" : escapeHtml(invoice.getCustomerPhone()),
                SalesFormatUtil.paymentMethodLabel(invoice.getPaymentMethod()),
                rxBlock,
                rows.toString(),
                SalesFormatUtil.formatVnd(invoice.getSubtotal()),
                SalesFormatUtil.formatVnd(invoice.getDiscountAmount()),
                SalesFormatUtil.formatVnd(invoice.getTotalAmount()),
                cashBlock
        );
    }

    public File saveInvoiceToFile(Window owner, InvoiceSummary invoice, List<InvoiceItemView> items, BigDecimal cashReceived)
            throws IOException {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Xuất hóa đơn " + invoice.getInvoiceCode());
        chooser.setInitialFileName(invoice.getInvoiceCode() + ".html");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("HTML Invoice (*.html)", "*.html"),
                new FileChooser.ExtensionFilter("Text Receipt (*.txt)", "*.txt")
        );
        File file = chooser.showSaveDialog(owner);
        if (file == null) {
            return null;
        }
        String content = file.getName().toLowerCase().endsWith(".txt")
                ? buildReceiptText(invoice, items, cashReceived)
                : buildReceiptHtml(invoice, items, cashReceived);
        Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);
        return file;
    }

    public boolean printReceiptText(Window owner, String receiptText) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            return false;
        }
        if (job.showPrintDialog(owner)) {
            Text textNode = new Text(receiptText);
            textNode.setFont(Font.font("Consolas", 10));
            TextFlow flow = new TextFlow(textNode);
            flow.setPrefWidth(480);
            boolean printed = job.printPage(flow);
            if (printed) {
                job.endJob();
                return true;
            }
        }
        return false;
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
