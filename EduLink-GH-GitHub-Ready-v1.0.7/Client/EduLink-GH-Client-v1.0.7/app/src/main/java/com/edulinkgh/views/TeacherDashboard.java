package com.edulinkgh.views;

import com.edulinkgh.MainApp;
import com.edulinkgh.utils.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.net.http.HttpResponse;
import java.util.*;

public class TeacherDashboard {

    private final AppShell shell;
    private List<String> sessions = new ArrayList<>();
    private String profileJson = "";

    public TeacherDashboard(AppShell shell) { this.shell = shell; }

    public ScrollPane getView() {
        StackPane overlay = new StackPane();
        VBox content = new VBox(20);
        content.setPadding(new Insets(20,20,100,20));

        HBox quickRow = new HBox(10);
        quickRow.setAlignment(Pos.CENTER_RIGHT);

        ProfileShortcutButton profileBtn =
            new ProfileShortcutButton(
                ApiClient.getCurrentUserName(),
                AppColors.GREEN,
                () -> MainApp.setScene(
                    new ProfileOverviewPage()
                        .getView(
                            "teacher",
                            MainApp.backAction()
                        )
                )
            );

        Button histBtn = UIFactory.ghostBtn("💳  Earnings", AppColors.GOLD);
        histBtn.setOnAction(e -> MainApp.setScene(
            new PaymentHistoryPage().getView("teacher", MainApp.backAction())));
        quickRow.getChildren().addAll(
            histBtn,
            profileBtn
        );
        content.getChildren().add(quickRow);

        VBox skeleton = SkeletonLoader.dashboardSkeleton();
        content.getChildren().add(skeleton);

        ScrollPane sp = new ScrollPane();
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:"+AppColors.BG+";-fx-background:"+AppColors.BG+";");
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        overlay.getChildren().add(content);
        sp.setContent(overlay);

        new Thread(() -> {
            try {
                HttpResponse<String> profileResp  = ApiClient.get("/users/me");
                HttpResponse<String> sessionsResp = ApiClient.get("/sessions/my/teacher");
                Platform.runLater(() -> {
                    content.getChildren().remove(skeleton);
                    if (ApiClient.isSuccess(profileResp))  profileJson = profileResp.body();
                    if (ApiClient.isSuccess(sessionsResp)) sessions = JsonParser.parseArray(sessionsResp.body());
                    content.getChildren().addAll(
                        buildProfileCard(),
                        buildStatsGrid(),
                        buildEarningsChart(overlay),
                        buildSessionsSection(overlay)
                    );
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    content.getChildren().remove(skeleton);
                    AlertUtil.showInline(overlay, "Could not load data. Is the backend running?", AlertUtil.Type.ERROR);
                    content.getChildren().addAll(buildProfileCard(), buildStatsGrid(),
                        buildEarningsChart(overlay), buildSessionsSection(overlay));
                });
            }
        }).start();
        return sp;
    }

    private VBox buildProfileCard() {
        String name    = profileJson.isEmpty() ? ApiClient.getCurrentUserName() : JsonParser.getString(profileJson,"fullName");
        String subject = profileJson.isEmpty() ? "" : JsonParser.getString(profileJson,"subject");
        String level   = profileJson.isEmpty() ? "" : JsonParser.getString(profileJson,"teachingLevel");
        String qual    = profileJson.isEmpty() ? "" : JsonParser.getString(profileJson,"qualification");
        double rating  = profileJson.isEmpty() ? 0.0 : JsonParser.getDouble(profileJson,"averageRating");
        long   reviews = profileJson.isEmpty() ? 0L  : JsonParser.getLong(profileJson,"reviewCount");
        boolean verified = !profileJson.isEmpty() && JsonParser.getBoolean(profileJson,"qualificationVerified");

        String initials = name != null && name.contains(" ")
            ? String.valueOf(name.charAt(0))+name.charAt(name.indexOf(" ")+1)
            : (name != null && name.length()>0 ? name.substring(0,1) : "T");

        VBox card = new VBox(0); card.setPadding(new Insets(24,28,24,28));
        Stop[] stops={new Stop(0,Color.web(AppColors.GREEN)),new Stop(1,Color.web("#0e5c35"))};
        card.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0,0,1,1,true,CycleMethod.NO_CYCLE,stops), new CornerRadii(20), Insets.EMPTY)));

        HBox topRow = new HBox(16); topRow.setAlignment(Pos.CENTER_LEFT);
        StackPane av = UIFactory.avatar(initials, "#2c9e6e", 60);
        VBox info = new VBox(2);
        Label badge = new Label("TEACHER PROFILE");
        badge.setFont(Font.font("System",FontWeight.BOLD,11));
        badge.setStyle("-fx-text-fill:#9DE8C0;");
        Label nameLbl = new Label(name != null ? name : "Teacher");
        nameLbl.setFont(Font.font("Georgia",FontWeight.BOLD,20));
        nameLbl.setStyle("-fx-text-fill:white;");
        Label subLevel = new Label(subject+(level.isEmpty()?"":" · "+level));
        subLevel.setFont(Font.font(12)); subLevel.setStyle("-fx-text-fill:#9DE8C0;");
        HBox starFull = new HBox(6); starFull.setAlignment(Pos.CENTER_LEFT);
        starFull.setPadding(new Insets(4,0,0,0));
        starFull.getChildren().addAll(UIFactory.stars(rating),
            UIFactory.boldLabel(String.format("%.1f",rating),"white",13),
            UIFactory.subLabel("("+reviews+" reviews)","#9DE8C0",12));
        info.getChildren().addAll(badge, nameLbl, subLevel, starFull);
        topRow.getChildren().addAll(av, info);

        VBox cardInner = new VBox(14);
        cardInner.getChildren().add(topRow);
        if (!qual.isEmpty()) {
            HBox qualBox = new HBox(8); qualBox.setPadding(new Insets(12,16,12,16));
            qualBox.setStyle("-fx-background-color:rgba(255,255,255,0.15);-fx-background-radius:12;");
            qualBox.setAlignment(Pos.CENTER_LEFT);
            Label qIcon = new Label("🎓"); qIcon.setFont(Font.font(16));
            Label qText = new Label(qual+(verified?" ✓ Verified":"  ⏳ Pending Verification"));
            qText.setFont(Font.font(12));
            qText.setStyle("-fx-text-fill:"+(verified?"#D0F0E4":AppColors.GOLD)+";");
            qualBox.getChildren().addAll(qIcon, qText);
            cardInner.getChildren().add(qualBox);
        }
        card.getChildren().add(cardInner);
        return card;
    }

    private GridPane buildStatsGrid() {
        long   sessionCount  = sessions.size();
        double totalEarnings = profileJson.isEmpty() ? 0.0 : JsonParser.getDouble(profileJson,"totalEarnings");
        long   reviewCount   = profileJson.isEmpty() ? 0L  : JsonParser.getLong(profileJson,"reviewCount");
        double rating        = profileJson.isEmpty() ? 0.0 : JsonParser.getDouble(profileJson,"averageRating");

        GridPane grid = new GridPane(); grid.setHgap(12); grid.setVgap(12);
        ColumnConstraints cc = new ColumnConstraints(); cc.setPercentWidth(50);
        grid.getColumnConstraints().addAll(cc, cc);
        Object[][] stats = {
            {"📡","Total Sessions",   String.valueOf(sessionCount),        AppColors.SKY},
            {"💰","Total Earnings",   "GHC "+String.format("%.2f",totalEarnings), AppColors.GOLD},
            {"👩‍🎓","Reviews",          String.valueOf(reviewCount),         AppColors.GREEN},
            {"⭐","My Rating",        String.format("%.1f",rating)+"/5",   AppColors.CORAL}
        };
        for (int i=0;i<stats.length;i++) {
            VBox tile = new VBox(4); tile.setPadding(new Insets(16));
            tile.setStyle("-fx-background-color:white;-fx-background-radius:16;" +
                "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.07),16,0,0,3);");
            Label icon = new Label((String)stats[i][0]); icon.setFont(Font.font(24));
            tile.getChildren().addAll(icon,
                UIFactory.boldLabel((String)stats[i][2],(String)stats[i][3],20),
                UIFactory.subLabel((String)stats[i][1],"#888888",11));
            grid.add(tile,i%2,i/2);
        }
        return grid;
    }

    private VBox buildEarningsChart(StackPane overlay) {
        VBox card = UIFactory.card(20,20);
        Label title = UIFactory.heading("Monthly Earnings (GHC)", 16);
        double totalEarnings = profileJson.isEmpty() ? 0.0 : JsonParser.getDouble(profileJson,"totalEarnings");
        double[] amounts = {totalEarnings*0.2,totalEarnings*0.28,totalEarnings*0.22,totalEarnings*0.35,totalEarnings*0.15};
        String[] months = {"Feb","Mar","Apr","May","Jun"};
        double max = Arrays.stream(amounts).max().orElse(1);

        Canvas canvas = new Canvas(400,130);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double barWidth=50, gap=(400-barWidth*5)/6.0, maxH=90;
        for (int i=0;i<5;i++) {
            double x=gap+i*(barWidth+gap), h=max>0?(amounts[i]/max)*maxH:0, y=maxH-h+10;
            Stop[] stops={new Stop(0,Color.web(AppColors.GOLD)),new Stop(1,Color.web(AppColors.GOLD+"99"))};
            gc.setFill(new LinearGradient(0,y,0,y+h,false,CycleMethod.NO_CYCLE,stops));
            gc.fillRoundRect(x,y,barWidth,h,8,8);
            gc.setFill(Color.web("#888888")); gc.setFont(Font.font(9));
            gc.fillText(String.format("%.0f",amounts[i]),x+4,y-4);
            gc.setFont(Font.font(10)); gc.fillText(months[i],x+barWidth/2-8,125);
        }

        HBox payout = new HBox(); payout.setPadding(new Insets(12,16,12,16));
        payout.setAlignment(Pos.CENTER_LEFT);
        payout.setStyle("-fx-background-color:"+AppColors.LIGHT_GOLD+";-fx-background-radius:12;");
        VBox payInfo = new VBox(2); HBox.setHgrow(payInfo,Priority.ALWAYS);
        payInfo.getChildren().addAll(
            UIFactory.subLabel("Pending Balance","#888888",11),
            UIFactory.boldLabel("GHC "+String.format("%.2f",totalEarnings*0.15),AppColors.NAVY,18)
        );
        Button withdrawBtn = UIFactory.primaryBtn("Withdraw →", AppColors.GREEN, "white");
        withdrawBtn.setPrefWidth(130);
        withdrawBtn.setOnAction(e -> {
            withdrawBtn.setText("Processing...");
            withdrawBtn.setDisable(true);
            double amt = totalEarnings * 0.15;
            String json = "{\"amount\":"+amt+",\"momoNumber\":\"0241234567\"}";
            new Thread(() -> {
                try {
                    HttpResponse<String> resp = ApiClient.post("/payments/withdraw", json);
                    Platform.runLater(() -> {
                        withdrawBtn.setText("Withdraw →"); withdrawBtn.setDisable(false);
                        if (ApiClient.isSuccess(resp))
                            AlertUtil.showInline(overlay, JsonParser.getString(resp.body(),"message"), AlertUtil.Type.SUCCESS);
                        else
                            AlertUtil.showInline(overlay, JsonParser.getError(resp.body()), AlertUtil.Type.ERROR);
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> { withdrawBtn.setText("Withdraw →"); withdrawBtn.setDisable(false);
                        AlertUtil.showInline(overlay,"Could not connect.",AlertUtil.Type.ERROR); });
                }
            }).start();
        });
        payout.getChildren().addAll(payInfo, withdrawBtn);
        card.getChildren().addAll(title, canvas, payout);
        return card;
    }

    private VBox buildSessionsSection(StackPane overlay) {
        VBox section = new VBox(10);
        section.getChildren().add(UIFactory.heading("My Sessions", 16));

        if (sessions.isEmpty()) {
            section.getChildren().add(buildEmptyState("No sessions yet","Schedule your first session below.","📡"));
        } else {
            for (String s : sessions) section.getChildren().add(buildSessionCard(s, overlay));
        }

        // Schedule new session button — navigates to ScheduleSessionPage
        Button schedule = UIFactory.primaryBtn("+ Schedule New Session", AppColors.NAVY, "white");
        schedule.setStyle(schedule.getStyle()+"-fx-background-radius:14;");
        schedule.setOnAction(e -> MainApp.setScene(
            new ScheduleSessionPage().getView(MainApp.backAction())
        ));
        section.getChildren().add(schedule);
        return section;
    }

    private HBox buildSessionCard(String s, StackPane overlay) {
        String subject   = JsonParser.getString(s,"subject");
        String status    = JsonParser.getString(s,"status");
        String scheduled = JsonParser.getString(s,"scheduledAt");
        long   enrolled  = JsonParser.getLong(s,"enrolledCount");
        long   sessionId = JsonParser.getLong(s,"id");
        String dateDisplay = scheduled.length()>10 ? scheduled.substring(0,10) : scheduled;

        HBox card = new HBox(12); card.setPadding(new Insets(14,18,14,18));
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color:white;-fx-background-radius:16;" +
            "-fx-border-color:#F0F0F0;-fx-border-width:1;-fx-border-radius:16;" +
            "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.06),16,0,0,3);");

        VBox info = new VBox(2); HBox.setHgrow(info,Priority.ALWAYS);
        info.getChildren().addAll(
            UIFactory.boldLabel(subject,AppColors.NAVY,14),
            UIFactory.subLabel(dateDisplay+" · "+enrolled+" students","#888888",12)
        );

        if ("LIVE".equals(status)) {
            // Show meeting link + end button
            String link = JsonParser.getString(s, "meetingLink");
            VBox liveBox = new VBox(6);
            if (!link.isEmpty()) {
                Label linkLbl = new Label("🔗 " + link);
                linkLbl.setFont(Font.font(11));
                linkLbl.setStyle("-fx-text-fill:"+AppColors.GREEN+";-fx-cursor:hand;");
                linkLbl.setWrapText(true);
                liveBox.getChildren().add(linkLbl);
            }
            Button end = UIFactory.smallBtn("End Session", AppColors.CORAL, "white");
            end.setOnAction(e -> {
                end.setText("Ending..."); end.setDisable(true);
                new Thread(() -> {
                    try {
                        HttpResponse<String> resp = ApiClient.post("/sessions/end/"+sessionId,"{}");
                        Platform.runLater(() -> {
                            if (ApiClient.isSuccess(resp)) {
                                AlertUtil.showInline(overlay,"Session ended successfully.",AlertUtil.Type.SUCCESS);
                                shell.navigateTo("teacher");
                            } else {
                                end.setText("End Session"); end.setDisable(false);
                                AlertUtil.showInline(overlay,JsonParser.getError(resp.body()),AlertUtil.Type.ERROR);
                            }
                        });
                    } catch(Exception ex) {
                        Platform.runLater(() -> { end.setText("End Session"); end.setDisable(false);
                            AlertUtil.showInline(overlay,"Cannot connect to server.",AlertUtil.Type.ERROR); });
                    }
                }).start();
            });
            liveBox.getChildren().add(end);
            card.getChildren().addAll(info, liveBox);
        } else if ("UPCOMING".equals(status)) {
            Button go = UIFactory.smallBtn("🔴 Go Live", AppColors.GREEN, "white");
            go.setStyle(go.getStyle()+"-fx-font-weight:bold;");
            go.setOnAction(e -> {
                // Confirm before going live
                javafx.scene.control.Alert confirm = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Start Live Session");
                confirm.setHeaderText("Go Live for " + subject + "?");
                confirm.setContentText("This will start the session and generate a meeting link for enrolled students.");
                confirm.showAndWait().ifPresent(result -> {
                    if (result == javafx.scene.control.ButtonType.OK) {
                        go.setText("Starting..."); go.setDisable(true);
                        new Thread(() -> {
                            try {
                                HttpResponse<String> resp = ApiClient.post("/sessions/start/"+sessionId,"{}");
                                Platform.runLater(() -> {
                                    if (ApiClient.isSuccess(resp)) {
                                        String link = JsonParser.getString(resp.body(),"meetingLink");
                                        AlertUtil.showInline(overlay,
                                            "🔴 Session is LIVE! Meeting link: "+link, AlertUtil.Type.SUCCESS);
                                        shell.navigateTo("teacher");
                                    } else {
                                        go.setText("🔴 Go Live"); go.setDisable(false);
                                        AlertUtil.showInline(overlay,JsonParser.getError(resp.body()),AlertUtil.Type.ERROR);
                                    }
                                });
                            } catch(Exception ex) {
                                Platform.runLater(() -> { go.setText("🔴 Go Live"); go.setDisable(false);
                                    AlertUtil.showInline(overlay,"Cannot connect to server.",AlertUtil.Type.ERROR); });
                            }
                        }).start();
                    }
                });
            });
            card.getChildren().addAll(info, go);
        } else if ("CANCELLED".equals(status)) {
            card.getChildren().addAll(info, UIFactory.badge("Cancelled", AppColors.CORAL));
        } else {
            card.getChildren().addAll(info, UIFactory.badge("Completed ✓", AppColors.GREEN));
        }
        return card;
    }

    private VBox buildEmptyState(String title, String sub, String icon) {
        VBox box = new VBox(10); box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(36,0,36,0));
        box.setStyle("-fx-background-color:white;-fx-background-radius:16;");
        Label iconLbl = new Label(icon); iconLbl.setFont(Font.font(40));
        box.getChildren().addAll(iconLbl, UIFactory.boldLabel(title,AppColors.NAVY,16),
            UIFactory.subLabel(sub,"#AAAAAA",13));
        return box;
    }

    private static final String LIGHT_GOLD = AppColors.LIGHT_GOLD;
}
