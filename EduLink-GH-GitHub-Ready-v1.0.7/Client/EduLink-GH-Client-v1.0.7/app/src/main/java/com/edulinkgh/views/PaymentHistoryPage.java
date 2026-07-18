package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.http.HttpResponse;
import java.util.*;

public class PaymentHistoryPage {

    public Parent getView(String role, Runnable onBack) {
        StackPane overlay = new StackPane();
        VBox root = new VBox(0);
        root.setPrefSize(480,820);
        root.setStyle("-fx-background-color:"+AppColors.BG+";");

        // Header
        VBox header = new VBox(4); header.setPadding(new Insets(40,28,60,28));
        String col  = "teacher".equals(role) ? AppColors.GREEN : AppColors.NAVY;
        String col2 = "teacher".equals(role) ? "#0e5c35" : "#1a2d6b";
        Stop[] stops={new Stop(0,Color.web(col)),new Stop(1,Color.web(col2))};
        header.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0,0,1,1,true,CycleMethod.NO_CYCLE,stops), CornerRadii.EMPTY, Insets.EMPTY)));

        Button back = new Button("← Back");
        back.setStyle("-fx-background-color:rgba(255,255,255,0.18);-fx-text-fill:white;" +
            "-fx-background-radius:10;-fx-padding:8 14 8 14;-fx-font-size:13px;-fx-cursor:hand;");
        back.setOnAction(e -> { if (onBack!=null) onBack.run(); });

        Label title = new Label("teacher".equals(role)?"Earnings & Payouts":"Payment History");
        title.setFont(Font.font("Georgia",FontWeight.BOLD,26));
        title.setStyle("-fx-text-fill:white;");

        Label loadingLbl = new Label("Loading...");
        loadingLbl.setFont(Font.font(12)); loadingLbl.setStyle("-fx-text-fill:#9BAAC7;");

        VBox.setMargin(back,  new Insets(0,0,18,0));
        VBox.setMargin(title, new Insets(0,0,14,0));
        header.getChildren().addAll(back, title, loadingLbl);

        // List
        ScrollPane sp = new ScrollPane();
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(sp,Priority.ALWAYS);

        VBox list = new VBox(0);
        list.setStyle("-fx-background-color:white;-fx-background-radius:28 28 0 0;");
        list.setTranslateY(-24);
        list.setPadding(new Insets(24,0,80,0));

        // Skeleton
        VBox skeleton = SkeletonLoader.dashboardSkeleton();
        list.getChildren().add(skeleton);

        sp.setContent(list);
        root.getChildren().addAll(header, sp);
        overlay.getChildren().add(root);
        StackPane.setAlignment(root, Pos.TOP_LEFT);

        // Load from API
        new Thread(() -> {
            try {
                HttpResponse<String> resp = ApiClient.get("/payments/history");
                Platform.runLater(() -> {
                    list.getChildren().remove(skeleton);
                    if (ApiClient.isSuccess(resp)) {
                        List<String> payments = JsonParser.parseArray(resp.body());

                        double total = payments.stream()
                            .filter(p -> JsonParser.getDouble(p,"amountGhc") > 0)
                            .mapToDouble(p -> JsonParser.getDouble(p,"amountGhc"))
                            .sum();

                        // Update header subtitle
                        header.getChildren().remove(loadingLbl);
                        HBox summary = buildSummary(total, payments.size(), col);
                        header.getChildren().add(summary);

                        if (payments.isEmpty()) {
                            VBox empty = new VBox(10); empty.setAlignment(Pos.CENTER);
                            empty.setPadding(new Insets(48,20,48,20));
                            Label icon = new Label("💳"); icon.setFont(Font.font(44));
                            empty.getChildren().addAll(icon,
                                UIFactory.boldLabel("No transactions yet","#333333",16),
                                UIFactory.subLabel("Your payment history will appear here.","#AAAAAA",13));
                            list.getChildren().add(empty);
                        } else {
                            Label monthLabel = new Label("  Recent Transactions");
                            monthLabel.setFont(Font.font("System",FontWeight.BOLD,12));
                            monthLabel.setStyle("-fx-text-fill:#AAAAAA;-fx-padding:0 0 8 20;");
                            list.getChildren().add(monthLabel);
                            payments.forEach(p -> list.getChildren().add(buildPaymentRow(p)));
                        }
                    } else {
                        header.getChildren().remove(loadingLbl);
                        AlertUtil.showInline(overlay,"Could not load payment history.",AlertUtil.Type.ERROR);
                    }
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    list.getChildren().remove(skeleton);
                    header.getChildren().remove(loadingLbl);
                    AlertUtil.showInline(overlay,"Cannot connect to server.",AlertUtil.Type.ERROR);
                });
            }
        }).start();

        return overlay;
    }

    private HBox buildSummary(double total, int count, String color) {
        HBox summary = new HBox(12); summary.setPadding(new Insets(12,16,12,16));
        summary.setStyle("-fx-background-color:rgba(255,255,255,0.15);-fx-background-radius:14;");
        summary.setAlignment(Pos.CENTER_LEFT);
        VBox totalBox = new VBox(2); HBox.setHgrow(totalBox,Priority.ALWAYS);
        totalBox.getChildren().addAll(
            UIFactory.subLabel("Total","rgba(255,255,255,0.7)",11),
            UIFactory.boldLabel("GHC "+String.format("%.2f",total),"white",22));
        VBox txBox = new VBox(2);
        txBox.getChildren().addAll(
            UIFactory.subLabel("Transactions","rgba(255,255,255,0.7)",11),
            UIFactory.boldLabel(String.valueOf(count),AppColors.GOLD,22));
        summary.getChildren().addAll(totalBox, txBox);
        return summary;
    }

    private HBox buildPaymentRow(String p) {
        String type   = JsonParser.getString(p,"type");
        String desc   = JsonParser.getString(p,"description");
        String date   = JsonParser.getString(p,"createdAt");
        double amount = JsonParser.getDouble(p,"amountGhc");
        String ref    = JsonParser.getString(p,"reference");
        String dateDisplay = date.length()>10?date.substring(0,10):date;

        boolean isCredit = amount > 0;
        String icon = switch(type) {
            case "SESSION_FEE"   -> "📡";
            case "PAYOUT"        -> "💳";
            case "REFUND"        -> "↩️";
            case "PLATFORM_FEE"  -> "🏦";
            default              -> "💰";
        };

        HBox row = new HBox(14); row.setPadding(new Insets(14,20,14,20));
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-border-color:#F0F0F0;-fx-border-width:0 0 1 0;");

        StackPane iconBox = new StackPane();
        iconBox.setMinSize(44,44); iconBox.setMaxSize(44,44);
        String bubbleColor = isCredit ? AppColors.GREEN : AppColors.CORAL;
        iconBox.setStyle("-fx-background-color:"+bubbleColor+"22;-fx-background-radius:22;");
        Label iconLbl = new Label(icon); iconLbl.setFont(Font.font(18));
        iconBox.getChildren().add(iconLbl);

        VBox info = new VBox(2); HBox.setHgrow(info,Priority.ALWAYS);
        Label descLbl = UIFactory.boldLabel(desc.isEmpty()?"Payment":desc, AppColors.NAVY, 13);
        descLbl.setWrapText(true);
        Label dateLbl = UIFactory.subLabel(dateDisplay+(ref.isEmpty()?"":"  ·  Ref: "+ref),"#888888",11);
        info.getChildren().addAll(descLbl, dateLbl);

        Label amtLbl = UIFactory.boldLabel(
            (isCredit?"+":"")+"GHC "+String.format("%.2f",amount),
            isCredit?AppColors.GREEN:AppColors.CORAL, 14);
        row.getChildren().addAll(iconBox, info, amtLbl);
        return row;
    }
}
