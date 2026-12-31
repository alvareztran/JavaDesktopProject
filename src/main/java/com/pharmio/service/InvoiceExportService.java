package com.pharmio.service;

import com.pharmio.model.sales.InvoiceItemView;
import com.pharmio.model.sales.InvoiceSummary;
import com.pharmio.util.PharmacistIcons;
import com.pharmio.util.SalesFormatUtil;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PageLayout;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.transform.Scale;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * Formats, renders, previews, prints, and exports Pharmio Pharmacy invoices
 * styled consistently with the Flat Enterprise White & Blue theme.
 */
public class InvoiceExportService {

    /**
     * Opens a clean, themed modal Stage displaying the visual invoice with Save
     * (.html/.txt), Print, and Close actions.
     */
    public void showInvoiceDialog(Window owner, InvoiceSummary invoice, List<InvoiceItemView> items,
            BigDecimal cashReceived, String subtitleMessage) {
        Stage stage = new Stage();
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Sales Invoice — " + invoice.getInvoiceCode());
        URL iconUrl = getClass().getResource("/images/pharmio-logo.png");
        if (iconUrl != null) {
            stage.getIcons().add(new Image(iconUrl.toExternalForm()));
        }

        // Top success/info bar
        HBox topStrip = new HBox(10);
        topStrip.setAlignment(Pos.CENTER_LEFT);
        topStrip.setPadding(new Insets(12, 20, 12, 20));
        topStrip.setStyle(
                "-fx-background-color: #FFFFFF; -fx-border-color: transparent transparent #E2E8F0 transparent; -fx-border-width: 0 0 1 0;");

        StackPane checkBadge = new StackPane(PharmacistIcons.create(PharmacistIcons.Icon.SHIELD_CHECK, 16, "#15803D"));
        checkBadge.setPrefSize(28, 28);
        checkBadge.setStyle("-fx-background-color: #DCFCE7; -fx-background-radius: 14;");

        Label statusMsg = new Label(subtitleMessage != null && !subtitleMessage.isBlank()
                ? subtitleMessage
                : "Invoice " + invoice.getInvoiceCode() + " ready to print or export.");
        statusMsg.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

        topStrip.getChildren().addAll(checkBadge, statusMsg);

        // Center scrollable invoice sheet
        VBox visualSheet = buildVisualInvoiceNode(invoice, items, cashReceived);
        StackPane paperContainer = new StackPane(visualSheet);
        paperContainer.setAlignment(Pos.TOP_CENTER);
        paperContainer.setPadding(new Insets(18, 22, 18, 22));
        paperContainer.setStyle("-fx-background-color: #F1F5F9;");

        ScrollPane scrollPane = new ScrollPane(paperContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #F1F5F9; -fx-background-color: #F1F5F9; -fx-border-color: transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        // Bottom clean action bar
        Button exportBtn = new Button("Save Invoice (.html / .txt)");
        exportBtn.getStyleClass().add("btn-primary");
        exportBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.FILE_TEXT, 15, "#FFFFFF"));
        exportBtn.setGraphicTextGap(7);
        exportBtn.setOnAction(e -> {
            try {
                File saved = saveInvoiceToFile(stage, invoice, items, cashReceived);
                if (saved != null) {
                    Alert ok = new Alert(Alert.AlertType.INFORMATION, "Saved invoice to:\n" + saved.getAbsolutePath(),
                            ButtonType.OK);
                    ok.setTitle("Invoice Exported");
                    ok.setHeaderText(null);
                    ok.initOwner(stage);
                    ok.showAndWait();
                }
            } catch (Exception ex) {
                Alert err = new Alert(Alert.AlertType.ERROR, ex.getMessage(), ButtonType.OK);
                err.setTitle("Export Error");
                err.setHeaderText(null);
                err.initOwner(stage);
                err.showAndWait();
            }
        });

        Button printBtn = new Button("Print Invoice");
        printBtn.getStyleClass().add("btn-secondary");
        printBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.PRINTER, 15, "#1E293B"));
        printBtn.setGraphicTextGap(7);
        printBtn.setOnAction(e -> {
            boolean printed = printVisualInvoice(stage, invoice, items, cashReceived);
            if (printed) {
                Alert ok = new Alert(Alert.AlertType.INFORMATION, "Invoice sent to printer successfully.",
                        ButtonType.OK);
                ok.setTitle("Print Invoice");
                ok.setHeaderText(null);
                ok.initOwner(stage);
                ok.showAndWait();
            }
        });

        Button closeBtn = new Button("Close");
        closeBtn.getStyleClass().add("btn-secondary");
        closeBtn.setMinWidth(84);
        closeBtn.setOnAction(e -> stage.close());

        Region footerSpacer = new Region();
        HBox.setHgrow(footerSpacer, Priority.ALWAYS);

        HBox actionBar = new HBox(10, exportBtn, printBtn, footerSpacer, closeBtn);
        actionBar.setAlignment(Pos.CENTER_LEFT);
        actionBar.setPadding(new Insets(12, 20, 14, 20));
        actionBar.setStyle(
                "-fx-background-color: #FFFFFF; -fx-border-color: #E2E8F0 transparent transparent transparent; -fx-border-width: 1 0 0 0;");

        VBox root = new VBox(topStrip, scrollPane, actionBar);
        root.setStyle("-fx-background-color: #F1F5F9;");

        double dialogHeight = Math.min(760, Math.max(610, 520 + items.size() * 44));
        Scene scene = new Scene(root, 760, dialogHeight);
        URL themeCss = getClass().getResource("/css/theme.css");
        if (themeCss != null) {
            scene.getStylesheets().add(themeCss.toExternalForm());
        }
        URL pharmCss = getClass().getResource("/css/pharmacist.css");
        if (pharmCss != null) {
            scene.getStylesheets().add(pharmCss.toExternalForm());
        }

        stage.setScene(scene);
        stage.setMinWidth(720);
        stage.setMinHeight(560);
        stage.centerOnScreen();
        stage.showAndWait();
    }

    /**
     * Builds a clean, publication-grade JavaFX paper-style invoice node for in-app
     * preview & printing.
     */
    public VBox buildVisualInvoiceNode(InvoiceSummary invoice, List<InvoiceItemView> items, BigDecimal cashReceived) {
        VBox paper = new VBox(0);
        paper.setPrefWidth(680);
        paper.setMaxWidth(680);
        paper.setStyle(
                "-fx-background-color: #FFFFFF;"
                        + "-fx-border-color: #CBD5E1;"
                        + "-fx-border-width: 1;"
                        + "-fx-border-radius: 10;"
                        + "-fx-background-radius: 10;"
                        + "-fx-effect: dropshadow(gaussian, rgba(15, 23, 42, 0.08), 16, 0, 0, 4);");

        // 1. Deep Enterprise Blue Header Banner (matches Pharmio Flat Enterprise
        // sidebar)
        HBox banner = new HBox(14);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.setPadding(new Insets(20, 26, 20, 26));
        banner.setStyle("-fx-background-color: #1D4ED8; -fx-background-radius: 9 9 0 0;");

        HBox brandBox = new HBox(12);
        brandBox.setAlignment(Pos.CENTER_LEFT);
        URL logoUrl = getClass().getResource("/images/pharmio-logo.png");
        if (logoUrl != null) {
            ImageView logo = new ImageView(new Image(logoUrl.toExternalForm()));
            logo.setFitWidth(36);
            logo.setFitHeight(36);
            logo.setPreserveRatio(true);
            StackPane logoHolder = new StackPane(logo);
            logoHolder.setMinSize(46, 46);
            logoHolder.setPrefSize(46, 46);
            logoHolder.setMaxSize(46, 46);
            logoHolder.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 10;");
            brandBox.getChildren().add(logoHolder);
        }
        VBox brandText = new VBox(2);
        Label brandName = new Label("PHARMIO PHARMACY");
        brandName.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
        Label brandSub = new Label("Better Health. Brighter Life.  •  Can Tho City, Vietnam");
        brandSub.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #DBEAFE;");
        Label brandTel = new Label("Hotline: 1900 6868  •  pharmio.vn");
        brandTel.setStyle("-fx-font-size: 11px; -fx-text-fill: #93C5FD;");
        brandText.getChildren().addAll(brandName, brandSub, brandTel);
        brandBox.getChildren().add(brandText);

        Region bannerSpacer = new Region();
        HBox.setHgrow(bannerSpacer, Priority.ALWAYS);

        VBox titleBox = new VBox(4);
        titleBox.setAlignment(Pos.CENTER_RIGHT);
        Label docTitle = new Label("SALES INVOICE");
        docTitle.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
        Label invNoBadge = new Label(invoice.getInvoiceCode());
        invNoBadge.setStyle(
                "-fx-background-color: rgba(255,255,255,0.18);"
                        + "-fx-text-fill: #FFFFFF;"
                        + "-fx-font-family: 'Consolas', monospace;"
                        + "-fx-font-size: 12px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-padding: 3 10 3 10;"
                        + "-fx-background-radius: 6;");
        Label invDate = new Label(SalesFormatUtil.formatDateTime(invoice.getInvoiceDate()));
        invDate.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #DBEAFE;");
        titleBox.getChildren().addAll(docTitle, invNoBadge, invDate);

        banner.getChildren().addAll(brandBox, bannerSpacer, titleBox);

        // Body container inside paper
        VBox body = new VBox(16);
        body.setPadding(new Insets(20, 26, 22, 26));

        // 2. Crisp 4-Column Metadata Strip
        GridPane metaGrid = new GridPane();
        metaGrid.setHgap(14);
        metaGrid.setPadding(new Insets(12, 14, 12, 14));
        metaGrid.setStyle(
                "-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8;");

        for (int i = 0; i < 4; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(i == 0 ? 31 : (i == 1 ? 25 : (i == 2 ? 24 : 20)));
            metaGrid.getColumnConstraints().add(cc);
        }

        String custSub = invoice.getCustomerPhone().isBlank() ? "Retail sale" : invoice.getCustomerPhone();
        String paySub = invoice.getTransactionCode().isBlank() ? "Paid in full"
                : "Ref: " + invoice.getTransactionCode();

        metaGrid.add(buildMetaColumn("CUSTOMER", invoice.getCustomerName(), custSub), 0, 0);
        metaGrid.add(buildMetaColumn("PHARMACIST", invoice.getStaffName(), "Dispensing Staff"), 1, 0);
        metaGrid.add(buildMetaColumn("PAYMENT", SalesFormatUtil.paymentMethodLabel(invoice.getPaymentMethod()), paySub),
                2, 0);
        metaGrid.add(buildStatusColumn(invoice.getStatus()), 3, 0);

        body.getChildren().add(metaGrid);

        // 3. Optional Doctor Prescription Box
        if (invoice.hasPrescription()) {
            VBox rxBox = new VBox(4);
            rxBox.setPadding(new Insets(10, 14, 10, 14));
            rxBox.setStyle(
                    "-fx-background-color: #FFFBEB; -fx-border-color: #FCD34D; -fx-border-radius: 8; -fx-background-radius: 8;");
            Label rxTitle = new Label("PRESCRIPTION DETAILS (Rx)  •  " + invoice.getPrescriptionCode());
            rxTitle.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #B45309;");
            StringBuilder rxLine = new StringBuilder("Doctor: ").append(invoice.getDoctorName());
            if (!invoice.getClinicName().isBlank()) {
                rxLine.append("   |   Clinic: ").append(invoice.getClinicName());
            }
            if (!invoice.getDiagnosis().isBlank()) {
                rxLine.append("\nDiagnosis: ").append(invoice.getDiagnosis());
            }
            Label rxDetail = new Label(rxLine.toString());
            rxDetail.setWrapText(true);
            rxDetail.setStyle("-fx-font-size: 12px; -fx-text-fill: #78350F;");
            rxBox.getChildren().addAll(rxTitle, rxDetail);
            body.getChildren().add(rxBox);
        }

        // 4. Structured Items Table
        VBox tableWrapper = new VBox(0);
        tableWrapper.setStyle("-fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8;");

        GridPane itemsGrid = new GridPane();
        ColumnConstraints colIdx = new ColumnConstraints(36);
        ColumnConstraints colName = new ColumnConstraints();
        colName.setHgrow(Priority.ALWAYS);
        ColumnConstraints colUnit = new ColumnConstraints(60);
        ColumnConstraints colQty = new ColumnConstraints(48);
        ColumnConstraints colPrice = new ColumnConstraints(104);
        ColumnConstraints colTotal = new ColumnConstraints(112);
        itemsGrid.getColumnConstraints().addAll(colIdx, colName, colUnit, colQty, colPrice, colTotal);

        addTableHeaderRow(itemsGrid, "#", "MEDICINE / PRODUCT", "UNIT", "QTY", "UNIT PRICE", "AMOUNT");

        int rowNum = 1;
        for (InvoiceItemView item : items) {
            boolean shaded = (rowNum % 2 == 0);
            VBox productCell = new VBox(2);
            Label pName = new Label(item.getProductName());
            pName.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
            pName.setWrapText(true);

            StringBuilder sub = new StringBuilder("Code: ").append(item.getProductCode())
                    .append("  •  Batch: ").append(item.getBatchNumber());
            if (!item.getDosage().isBlank()) {
                sub.append("\nDosage: ").append(item.getDosage());
            }
            Label pSub = new Label(sub.toString());
            pSub.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
            pSub.setWrapText(true);
            productCell.getChildren().addAll(pName, pSub);

            String rowStyle = (shaded ? "-fx-background-color: #F8FAFC;" : "-fx-background-color: #FFFFFF;")
                    + "-fx-border-color: #E2E8F0 transparent transparent transparent; -fx-border-width: 1 0 0 0;";

            addStyledCell(itemsGrid, 0, rowNum, new Label(String.valueOf(rowNum)), Pos.CENTER, rowStyle,
                    "-fx-font-size: 12px; -fx-text-fill: #64748B;");
            addStyledNodeCell(itemsGrid, 1, rowNum, productCell, Pos.CENTER_LEFT, rowStyle);
            addStyledCell(itemsGrid, 2, rowNum, new Label(item.getUnit()), Pos.CENTER, rowStyle,
                    "-fx-font-size: 12px; -fx-text-fill: #475569;");
            addStyledCell(itemsGrid, 3, rowNum, new Label(String.valueOf(item.getQuantity())), Pos.CENTER, rowStyle,
                    "-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
            addStyledCell(itemsGrid, 4, rowNum, new Label(SalesFormatUtil.formatVnd(item.getUnitPrice())),
                    Pos.CENTER_RIGHT, rowStyle, "-fx-font-size: 12px; -fx-text-fill: #475569;");
            addStyledCell(itemsGrid, 5, rowNum, new Label(SalesFormatUtil.formatVnd(item.getLineTotal())),
                    Pos.CENTER_RIGHT, rowStyle, "-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
            rowNum++;
        }

        tableWrapper.getChildren().add(itemsGrid);
        body.getChildren().add(tableWrapper);

        // 5. Balanced Two-Column Bottom Section (Left: Notes & Policy | Right: Totals
        // Summary)
        HBox bottomSplit = new HBox(18);
        bottomSplit.setAlignment(Pos.TOP_LEFT);

        // Left: Verification & Return Policy Note (fills left area cleanly!)
        VBox notesBox = new VBox(8);
        HBox.setHgrow(notesBox, Priority.ALWAYS);
        notesBox.setPadding(new Insets(14, 16, 14, 16));
        notesBox.setStyle(
                "-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8;");

        Label noteHeading = new Label("DISPENSING & RETURN POLICY");
        noteHeading.setStyle("-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #64748B;");

        Label noteBody = new Label(
                "• Please check your medications and change before leaving the counter.\n"
                        + "• Retain this invoice for pharmacist consultations or eligible returns.\n"
                        + "• Store medicines in a cool, dry place out of reach of children.");
        noteBody.setWrapText(true);
        noteBody.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569; -fx-line-spacing: 2;");

        HBox verifiedRow = new HBox(6);
        verifiedRow.setAlignment(Pos.CENTER_LEFT);
        verifiedRow.setPadding(new Insets(4, 0, 0, 0));
        verifiedRow.getChildren().addAll(
                PharmacistIcons.create(PharmacistIcons.Icon.SHIELD_CHECK, 14, "#15803D"),
                styledLabel("Verified by PHARMIO POS System",
                        "-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #15803D;"));
        notesBox.getChildren().addAll(noteHeading, noteBody, verifiedRow);

        // Right: Totals Summary Card
        VBox totalsCard = new VBox(6);
        totalsCard.setPrefWidth(275);
        totalsCard.setMinWidth(275);
        totalsCard.setPadding(new Insets(12, 16, 12, 16));
        totalsCard.setStyle(
                "-fx-background-color: #FFFFFF; -fx-border-color: #CBD5E1; -fx-border-radius: 8; -fx-background-radius: 8;");

        boolean hasDiscount = invoice.getDiscountAmount() != null
                && invoice.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0;
        String discountText = hasDiscount ? "-" + SalesFormatUtil.formatVnd(invoice.getDiscountAmount()) : "0 VND";
        String discountColor = hasDiscount ? "#15803D" : "#64748B";

        // Highlighted Total Bar
        HBox totalHighlight = buildSummaryRow("TOTAL AMOUNT", SalesFormatUtil.formatVnd(invoice.getTotalAmount()), true,
                "#1D4ED8");
        totalHighlight.setPadding(new Insets(8, 10, 8, 10));
        totalHighlight.setStyle("-fx-background-color: #EFF6FF; -fx-background-radius: 6;");

        totalsCard.getChildren().addAll(
                buildSummaryRow("Subtotal", SalesFormatUtil.formatVnd(invoice.getSubtotal()), false, "#334155"),
                buildSummaryRow("Discount", discountText, false, discountColor),
                totalHighlight);

        BigDecimal effectiveCash = cashReceived != null && cashReceived.compareTo(BigDecimal.ZERO) > 0
                ? cashReceived
                : invoice.getCashReceived();
        if (effectiveCash != null && effectiveCash.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal change = effectiveCash.subtract(invoice.getTotalAmount()).max(BigDecimal.ZERO);
            totalsCard.getChildren().addAll(
                    new Separator(),
                    buildSummaryRow("Cash Received", SalesFormatUtil.formatVnd(effectiveCash), false, "#334155"),
                    buildSummaryRow("Change Returned", SalesFormatUtil.formatVnd(change), false, "#15803D"));
        }

        bottomSplit.getChildren().addAll(notesBox, totalsCard);
        body.getChildren().add(bottomSplit);

        // 6. Clean Footer Strip
        HBox footerBar = new HBox();
        footerBar.setAlignment(Pos.CENTER);
        footerBar.setPadding(new Insets(10, 26, 12, 26));
        footerBar.setStyle(
                "-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0 transparent transparent transparent; -fx-border-width: 1 0 0 0; -fx-background-radius: 0 0 9 9;");
        Label thanks = new Label("Thank you for trusting PHARMIO Pharmacy — Wishing you good health!");
        thanks.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #475569;");
        footerBar.getChildren().add(thanks);

        paper.getChildren().addAll(banner, body, footerBar);
        return paper;
    }

    /**
     * Generates a cleanly aligned 68-character fixed-width plain-text invoice
     * receipt.
     */
    public String buildReceiptText(InvoiceSummary invoice, List<InvoiceItemView> items, BigDecimal cashReceived) {
        final String doubleLine = "====================================================================";
        final String singleLine = "--------------------------------------------------------------------";
        StringBuilder sb = new StringBuilder();

        sb.append(doubleLine).append("\n");
        sb.append(centerText("PHARMIO PHARMACY - CAN THO, VIETNAM", 68)).append("\n");
        sb.append(centerText("Better Health. Brighter Life.", 68)).append("\n");
        sb.append(centerText("SALES INVOICE", 68)).append("\n");
        sb.append(doubleLine).append("\n");

        sb.append(String.format("%-16s: %s%n", "Invoice No.", invoice.getInvoiceCode()));
        sb.append(
                String.format("%-16s: %s%n", "Date & Time", SalesFormatUtil.formatDateTime(invoice.getInvoiceDate())));
        sb.append(String.format("%-16s: %s%n", "Pharmacist", invoice.getStaffName()));
        sb.append(String.format("%-16s: %s%s%n", "Customer",
                invoice.getCustomerName(),
                invoice.getCustomerPhone().isBlank() ? "" : " (" + invoice.getCustomerPhone() + ")"));
        sb.append(String.format("%-16s: %s%s%n", "Payment Method",
                SalesFormatUtil.paymentMethodLabel(invoice.getPaymentMethod()),
                invoice.getTransactionCode().isBlank() ? "" : " (Ref: " + invoice.getTransactionCode() + ")"));
        sb.append(String.format("%-16s: %s%n", "Status", SalesFormatUtil.invoiceStatusLabel(invoice.getStatus())));

        if (invoice.hasPrescription()) {
            sb.append(singleLine).append("\n");
            sb.append("PRESCRIPTION INFORMATION (Rx)\n");
            sb.append(String.format("  %-14s: %s%n", "Rx Code", invoice.getPrescriptionCode()));
            sb.append(String.format("  %-14s: %s%n", "Doctor", invoice.getDoctorName()));
            if (!invoice.getClinicName().isBlank()) {
                sb.append(String.format("  %-14s: %s%n", "Clinic", invoice.getClinicName()));
            }
            if (!invoice.getDiagnosis().isBlank()) {
                sb.append(String.format("  %-14s: %s%n", "Diagnosis", invoice.getDiagnosis()));
            }
        }

        sb.append(singleLine).append("\n");
        sb.append(String.format("%-3s %-27s %4s %15s %15s%n", "#", "Item Description", "Qty", "Unit Price", "Amount"));
        sb.append(singleLine).append("\n");

        int idx = 1;
        for (InvoiceItemView item : items) {
            String name = item.getProductName();
            if (name.length() > 27) {
                name = name.substring(0, 24) + "...";
            }
            sb.append(String.format("%-3d %-27s %4d %15s %15s%n",
                    idx++,
                    name,
                    item.getQuantity(),
                    SalesFormatUtil.formatVnd(item.getUnitPrice()),
                    SalesFormatUtil.formatVnd(item.getLineTotal())));
            sb.append(String.format("    Code: %s | Unit: %s | Batch: %s%n",
                    item.getProductCode(), item.getUnit(), item.getBatchNumber()));
            if (!item.getDosage().isBlank()) {
                sb.append(String.format("    Dosage: %s%n", item.getDosage()));
            }
        }

        sb.append(singleLine).append("\n");
        boolean hasDiscount = invoice.getDiscountAmount() != null
                && invoice.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0;
        sb.append(String.format("%48s %19s%n", "Subtotal:", SalesFormatUtil.formatVnd(invoice.getSubtotal())));
        sb.append(String.format("%48s %19s%n", "Discount:",
                hasDiscount ? "-" + SalesFormatUtil.formatVnd(invoice.getDiscountAmount()) : "0 VND"));
        sb.append(String.format("%48s %19s%n", "TOTAL AMOUNT:", SalesFormatUtil.formatVnd(invoice.getTotalAmount())));

        BigDecimal effectiveCash = cashReceived != null && cashReceived.compareTo(BigDecimal.ZERO) > 0
                ? cashReceived
                : invoice.getCashReceived();
        if (effectiveCash != null && effectiveCash.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal change = effectiveCash.subtract(invoice.getTotalAmount()).max(BigDecimal.ZERO);
            sb.append(String.format("%48s %19s%n", "Cash Received:", SalesFormatUtil.formatVnd(effectiveCash)));
            sb.append(String.format("%48s %19s%n", "Change Returned:", SalesFormatUtil.formatVnd(change)));
        }

        sb.append(doubleLine).append("\n");
        sb.append(centerText("Thank you for choosing PHARMIO Pharmacy!", 68)).append("\n");
        sb.append(centerText("Please keep this receipt for consultations or returns.", 68)).append("\n");
        sb.append(doubleLine).append("\n");
        return sb.toString();
    }

    /**
     * Generates a clean, print-ready HTML invoice matching the exact blue-banner
     * visual design.
     */
    public String buildReceiptHtml(InvoiceSummary invoice, List<InvoiceItemView> items, BigDecimal cashReceived) {
        StringBuilder rows = new StringBuilder();
        int idx = 1;
        for (InvoiceItemView item : items) {
            rows.append("<tr>")
                    .append("<td class='center muted'>").append(idx++).append("</td>")
                    .append("<td><div class='item-name'>").append(escapeHtml(item.getProductName())).append("</div>")
                    .append("<div class='muted'>Code: ").append(escapeHtml(item.getProductCode()))
                    .append(" &bull; Batch: ").append(escapeHtml(item.getBatchNumber()))
                    .append(item.getDosage().isBlank() ? "" : " &bull; Dosage: " + escapeHtml(item.getDosage()))
                    .append("</div></td>")
                    .append("<td class='center'>").append(escapeHtml(item.getUnit())).append("</td>")
                    .append("<td class='center bold'>").append(item.getQuantity()).append("</td>")
                    .append("<td class='right num'>").append(SalesFormatUtil.formatVnd(item.getUnitPrice()))
                    .append("</td>")
                    .append("<td class='right num bold'>").append(SalesFormatUtil.formatVnd(item.getLineTotal()))
                    .append("</td>")
                    .append("</tr>");
        }

        String rxBlock = "";
        if (invoice.hasPrescription()) {
            rxBlock = """
                    <div class="rx-box">
                        <div class="rx-title">PRESCRIPTION DETAILS (Rx) &bull; %s</div>
                        <div class="rx-meta">
                            <span><strong>Doctor:</strong> %s</span>
                            %s
                            %s
                        </div>
                    </div>
                    """.formatted(
                    escapeHtml(invoice.getPrescriptionCode()),
                    escapeHtml(invoice.getDoctorName()),
                    invoice.getClinicName().isBlank() ? ""
                            : "<span><strong>Clinic:</strong> " + escapeHtml(invoice.getClinicName()) + "</span>",
                    invoice.getDiagnosis().isBlank() ? ""
                            : "<span><strong>Diagnosis:</strong> " + escapeHtml(invoice.getDiagnosis()) + "</span>");
        }

        boolean hasDiscount = invoice.getDiscountAmount() != null
                && invoice.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0;
        String discountHtml = hasDiscount
                ? "<span class='num green'>-" + SalesFormatUtil.formatVnd(invoice.getDiscountAmount()) + "</span>"
                : "<span class='num muted'>0 VND</span>";

        String cashBlock = "";
        BigDecimal effectiveCash = cashReceived != null && cashReceived.compareTo(BigDecimal.ZERO) > 0
                ? cashReceived
                : invoice.getCashReceived();
        if (effectiveCash != null && effectiveCash.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal change = effectiveCash.subtract(invoice.getTotalAmount()).max(BigDecimal.ZERO);
            cashBlock = """
                    <div class="summary-divider"></div>
                    <div class="summary-row"><span>Cash Received</span><span class="num">%s</span></div>
                    <div class="summary-row"><span>Change Returned</span><span class="num green">%s</span></div>
                    """.formatted(SalesFormatUtil.formatVnd(effectiveCash), SalesFormatUtil.formatVnd(change));
        }

        String payDisplay = SalesFormatUtil.paymentMethodLabel(invoice.getPaymentMethod())
                + (invoice.getTransactionCode().isBlank() ? "" : " (Ref: " + invoice.getTransactionCode() + ")");

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8"/>
                    <title>Invoice %s - PHARMIO Pharmacy</title>
                    <style>
                        * { box-sizing: border-box; }
                        body { font-family: 'Segoe UI', -apple-system, BlinkMacSystemFont, sans-serif; background: #F1F5F9; color: #0F172A; margin: 0; padding: 32px 16px; }
                        .invoice { max-width: 820px; margin: 0 auto; background: #FFFFFF; border: 1px solid #CBD5E1; border-radius: 12px; overflow: hidden; box-shadow: 0 10px 28px rgba(15, 23, 42, 0.08); }
                        .banner { background: #1D4ED8; color: #FFFFFF; padding: 24px 32px; display: flex; justify-content: space-between; align-items: center; }
                        .brand { font-size: 24px; font-weight: 800; letter-spacing: 0.4px; }
                        .tagline { color: #DBEAFE; font-size: 13px; margin-top: 3px; }
                        .addr { color: #93C5FD; font-size: 12px; margin-top: 3px; }
                        .doc-title { font-size: 20px; font-weight: 800; letter-spacing: 0.6px; }
                        .inv-no { display: inline-block; background: rgba(255,255,255,0.18); font-family: Consolas, monospace; font-size: 13px; font-weight: 700; padding: 4px 12px; border-radius: 6px; margin-top: 6px; }
                        .inv-date { font-size: 12px; color: #DBEAFE; margin-top: 5px; }
                        .body { padding: 24px 32px; }
                        .meta { display: grid; grid-template-columns: 1.2fr 1fr 1fr 0.8fr; gap: 16px; background: #F8FAFC; border: 1px solid #E2E8F0; border-radius: 8px; padding: 14px 18px; margin-bottom: 18px; }
                        .meta-label { color: #64748B; font-size: 10.5px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.4px; }
                        .meta-val { color: #0F172A; font-weight: 700; font-size: 13.5px; margin-top: 3px; }
                        .meta-sub { color: #64748B; font-size: 11.5px; margin-top: 2px; }
                        .status-pill { display: inline-block; background: #DCFCE7; color: #15803D; font-weight: 700; font-size: 11.5px; padding: 3px 10px; border-radius: 999px; margin-top: 4px; }
                        .rx-box { background: #FFFBEB; border: 1px solid #FCD34D; border-radius: 8px; padding: 12px 16px; margin-bottom: 18px; font-size: 13px; }
                        .rx-title { font-weight: 700; color: #B45309; font-size: 12px; margin-bottom: 6px; }
                        .rx-meta { display: flex; flex-wrap: wrap; gap: 6px 20px; color: #78350F; }
                        table { width: 100%%; border-collapse: collapse; border: 1px solid #E2E8F0; border-radius: 8px; overflow: hidden; font-size: 13px; }
                        thead th { background: #F1F5F9; color: #475569; font-weight: 700; font-size: 11px; text-transform: uppercase; letter-spacing: 0.4px; padding: 11px 10px; text-align: left; border-bottom: 1px solid #CBD5E1; }
                        tbody td { padding: 11px 10px; border-bottom: 1px solid #E2E8F0; vertical-align: top; }
                        tbody tr:nth-child(even) { background: #F8FAFC; }
                        .item-name { font-weight: 700; color: #0F172A; }
                        .muted { color: #64748B; font-size: 11.5px; margin-top: 2px; }
                        .center { text-align: center; }
                        .right { text-align: right; }
                        .bold { font-weight: 700; }
                        .green { color: #15803D; font-weight: 700; }
                        .num { font-variant-numeric: tabular-nums; white-space: nowrap; }
                        .bottom-grid { display: grid; grid-template-columns: 1fr 310px; gap: 20px; margin-top: 20px; align-items: start; }
                        .policy { background: #F8FAFC; border: 1px solid #E2E8F0; border-radius: 8px; padding: 14px 16px; font-size: 12px; color: #475569; line-height: 1.6; }
                        .policy-title { font-size: 11px; font-weight: 700; color: #64748B; text-transform: uppercase; margin-bottom: 6px; }
                        .summary { background: #FFFFFF; border: 1px solid #CBD5E1; border-radius: 8px; padding: 14px 16px; font-size: 13.5px; }
                        .summary-row { display: flex; justify-content: space-between; padding: 5px 0; }
                        .summary-divider { border-top: 1px solid #E2E8F0; margin: 6px 0; }
                        .summary-total { background: #EFF6FF; color: #1D4ED8; font-size: 16px; font-weight: 800; padding: 9px 10px; border-radius: 6px; margin: 6px 0; }
                        .signatures { display: grid; grid-template-columns: 1fr 1fr; gap: 40px; margin-top: 28px; text-align: center; font-size: 12.5px; color: #475569; }
                        .sig-line { border-top: 1px dashed #CBD5E1; margin-top: 42px; padding-top: 6px; }
                        .footer { background: #F8FAFC; border-top: 1px solid #E2E8F0; text-align: center; color: #475569; font-size: 12px; font-weight: 600; padding: 14px 20px; }
                        @media print {
                            body { background: #FFFFFF; padding: 0; }
                            .invoice { box-shadow: none; border: none; max-width: 100%%; }
                            .banner { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
                        }
                    </style>
                </head>
                <body>
                    <div class="invoice">
                        <div class="banner">
                            <div>
                                <div class="brand">PHARMIO PHARMACY</div>
                                <div class="tagline">Better Health. Brighter Life. &bull; Can Tho City, Vietnam</div>
                                <div class="addr">Hotline: 1900 6868 &bull; pharmio.vn</div>
                            </div>
                            <div class="right">
                                <div class="doc-title">SALES INVOICE</div>
                                <div class="inv-no">%s</div>
                                <div class="inv-date">%s</div>
                            </div>
                        </div>

                        <div class="body">
                            <div class="meta">
                                <div>
                                    <div class="meta-label">Customer</div>
                                    <div class="meta-val">%s</div>
                                    <div class="meta-sub">%s</div>
                                </div>
                                <div>
                                    <div class="meta-label">Pharmacist</div>
                                    <div class="meta-val">%s</div>
                                    <div class="meta-sub">Dispensing Staff</div>
                                </div>
                                <div>
                                    <div class="meta-label">Payment</div>
                                    <div class="meta-val">%s</div>
                                    <div class="meta-sub">Paid in full</div>
                                </div>
                                <div>
                                    <div class="meta-label">Status</div>
                                    <div><span class="status-pill">%s</span></div>
                                </div>
                            </div>

                            %s

                            <table>
                                <thead>
                                    <tr>
                                        <th class="center" style="width: 38px;">#</th>
                                        <th>Medicine / Product</th>
                                        <th class="center" style="width: 72px;">Unit</th>
                                        <th class="center" style="width: 56px;">Qty</th>
                                        <th class="right" style="width: 124px;">Unit Price</th>
                                        <th class="right" style="width: 132px;">Amount</th>
                                    </tr>
                                </thead>
                                <tbody>%s</tbody>
                            </table>

                            <div class="bottom-grid">
                                <div class="policy">
                                    <div class="policy-title">Dispensing &amp; Return Policy</div>
                                    &bull; Please check your medications and change before leaving the counter.<br/>
                                    &bull; Retain this invoice for pharmacist consultations or eligible returns.<br/>
                                    &bull; Store medicines in a cool, dry place out of reach of children.
                                </div>
                                <div class="summary">
                                    <div class="summary-row"><span>Subtotal</span><span class="num bold">%s</span></div>
                                    <div class="summary-row"><span>Discount</span>%s</div>
                                    <div class="summary-row summary-total"><span>TOTAL AMOUNT</span><span class="num">%s</span></div>
                                    %s
                                </div>
                            </div>

                            <div class="signatures">
                                <div>
                                    <strong>Customer Signature</strong>
                                    <div class="sig-line">%s</div>
                                </div>
                                <div>
                                    <strong>Pharmacist Signature</strong>
                                    <div class="sig-line">%s</div>
                                </div>
                            </div>
                        </div>

                        <div class="footer">
                            Thank you for trusting PHARMIO Pharmacy &mdash; Wishing you good health!
                        </div>
                    </div>
                </body>
                </html>
                """
                .formatted(
                        escapeHtml(invoice.getInvoiceCode()),
                        escapeHtml(invoice.getInvoiceCode()),
                        SalesFormatUtil.formatDateTime(invoice.getInvoiceDate()),
                        escapeHtml(invoice.getCustomerName()),
                        invoice.getCustomerPhone().isBlank() ? "Retail sale" : escapeHtml(invoice.getCustomerPhone()),
                        escapeHtml(invoice.getStaffName()),
                        escapeHtml(payDisplay),
                        escapeHtml(SalesFormatUtil.invoiceStatusLabel(invoice.getStatus())),
                        rxBlock,
                        rows.toString(),
                        SalesFormatUtil.formatVnd(invoice.getSubtotal()),
                        discountHtml,
                        SalesFormatUtil.formatVnd(invoice.getTotalAmount()),
                        cashBlock,
                        escapeHtml(invoice.getCustomerName()),
                        escapeHtml(invoice.getStaffName()));
    }

    public File saveInvoiceToFile(Window owner, InvoiceSummary invoice, List<InvoiceItemView> items,
            BigDecimal cashReceived)
            throws IOException {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Invoice " + invoice.getInvoiceCode());
        chooser.setInitialFileName(invoice.getInvoiceCode() + ".html");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Printable HTML Invoice (*.html)", "*.html"),
                new FileChooser.ExtensionFilter("Plain Text Receipt (*.txt)", "*.txt"));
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

    /**
     * Prints the visual JavaFX invoice layout scaled neatly to the printer's page
     * width.
     */
    public boolean printVisualInvoice(Window owner, InvoiceSummary invoice, List<InvoiceItemView> items,
            BigDecimal cashReceived) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            return false;
        }
        if (job.showPrintDialog(owner)) {
            VBox printable = buildVisualInvoiceNode(invoice, items, cashReceived);
            printable.applyCss();
            printable.layout();

            PageLayout layout = job.getJobSettings().getPageLayout();
            double printableWidth = layout.getPrintableWidth();
            double nodeWidth = printable.getPrefWidth();
            if (nodeWidth > 0 && printableWidth > 0) {
                double scaleFactor = Math.min(1.0, printableWidth / nodeWidth);
                printable.getTransforms().add(new Scale(scaleFactor, scaleFactor));
            }

            boolean printed = job.printPage(printable);
            if (printed) {
                job.endJob();
                return true;
            }
        }
        return false;
    }

    // --- UI Construction Helpers ---

    private VBox buildMetaColumn(String label, String value, String subtext) {
        VBox box = new VBox(2);
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        Label val = new Label(value != null && !value.isBlank() ? value : "—");
        val.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        val.setWrapText(true);
        Label sub = new Label(subtext != null ? subtext : "");
        sub.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        sub.setWrapText(true);
        box.getChildren().addAll(lbl, val, sub);
        return box;
    }

    private VBox buildStatusColumn(String dbStatus) {
        VBox box = new VBox(4);
        Label lbl = new Label("STATUS");
        lbl.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        Label pill = new Label(SalesFormatUtil.invoiceStatusLabel(dbStatus));
        String pillStyle = switch (dbStatus != null ? dbStatus : "Completed") {
            case "Completed" -> "-fx-background-color: #DCFCE7; -fx-text-fill: #15803D;";
            case "PartiallyReturned" -> "-fx-background-color: #FEF3C7; -fx-text-fill: #B45309;";
            default -> "-fx-background-color: #FEE2E2; -fx-text-fill: #B91C1C;";
        };
        pill.setStyle(pillStyle
                + " -fx-font-size: 11.5px; -fx-font-weight: bold; -fx-padding: 3 10 3 10; -fx-background-radius: 12;");
        box.getChildren().addAll(lbl, pill);
        return box;
    }

    private void addTableHeaderRow(GridPane grid, String... headers) {
        String bg = "-fx-background-color: #F1F5F9; -fx-border-color: transparent transparent #CBD5E1 transparent; -fx-border-width: 0 0 1 0;";
        String textStyle = "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #475569;";
        Pos[] aligns = { Pos.CENTER, Pos.CENTER_LEFT, Pos.CENTER, Pos.CENTER, Pos.CENTER_RIGHT, Pos.CENTER_RIGHT };
        for (int c = 0; c < headers.length; c++) {
            addStyledCell(grid, c, 0, new Label(headers[c]), aligns[c], bg, textStyle);
        }
    }

    private void addStyledCell(GridPane grid, int col, int row, Label label, Pos align, String containerStyle,
            String labelStyle) {
        label.setStyle(labelStyle);
        addStyledNodeCell(grid, col, row, label, align, containerStyle);
    }

    private void addStyledNodeCell(GridPane grid, int col, int row, Node content, Pos align, String containerStyle) {
        StackPane cell = new StackPane(content);
        cell.setAlignment(align);
        cell.setPadding(new Insets(9, 10, 9, 10));
        cell.setStyle(containerStyle);
        GridPane.setHalignment(cell, HPos.LEFT);
        GridPane.setFillWidth(cell, true);
        GridPane.setFillHeight(cell, true);
        grid.add(cell, col, row);
    }

    private HBox buildSummaryRow(String label, String value, boolean emphasize, String valueColorHex) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        Label l = new Label(label);
        l.setStyle(emphasize
                ? "-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E3A8A;"
                : "-fx-font-size: 12.5px; -fx-text-fill: #475569;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label v = new Label(value);
        v.setStyle((emphasize ? "-fx-font-size: 15px; -fx-font-weight: bold;"
                : "-fx-font-size: 12.5px; -fx-font-weight: bold;")
                + " -fx-text-fill: " + valueColorHex + ";");
        row.getChildren().addAll(l, spacer, v);
        return row;
    }

    private Label styledLabel(String text, String style) {
        Label l = new Label(text);
        l.setStyle(style);
        return l;
    }

    private String centerText(String text, int width) {
        if (text == null)
            return "";
        if (text.length() >= width)
            return text;
        int pad = (width - text.length()) / 2;
        return " ".repeat(pad) + text;
    }

    private String escapeHtml(String s) {
        if (s == null)
            return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
