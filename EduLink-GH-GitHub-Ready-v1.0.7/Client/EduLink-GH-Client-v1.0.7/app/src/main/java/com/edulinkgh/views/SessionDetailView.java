package com.edulinkgh.views;

import com.edulinkgh.models.AppData;
import com.edulinkgh.utils.AlertUtil;
import com.edulinkgh.utils.AppColors;
import com.edulinkgh.utils.UIFactory;
import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

public class SessionDetailView {

    public Parent getView(AppData.Session session, AppData.Teacher teacher, Runnable onBack) {
        StackPane overlay = new StackPane();

        VBox root = new VBox(0);
        root.setPrefSize(480, 820);
        root.setStyle("-fx-background-color:" + AppColors.BG + ";");

        boolean isLive = "live".equals(session.status());

        // Header
        VBox header = new VBox(0);
        header.setPadding(new Insets(40, 28, 60, 28));
        String headerFrom = isLive ? AppColors.CORAL : AppColors.NAVY;
        String headerTo   = isLive ? "#a82a18"        : "#1a2d6b";
        Stop[] stops = { new Stop(0, Color.web(headerFrom)), new Stop(1, Color.web(headerTo)) };
        header.setBackground(new Background(new BackgroundFill(
            new LinearGradient(0,0,1,1,true,CycleMethod.NO_CYCLE,stops), CornerRadii.EMPTY, Insets.EMPTY)));

        Button back = new Button("← Back");
        back.setStyle("-fx-background-color:rgba(255,255,255,0.18);-fx-text-fill:white;" +
            "-fx-background-radius:10;-fx-padding:8 14 8 14;-fx-font-size:13px;-fx-cursor:hand;");
        back.setOnAction(e -> { if (onBack != null) onBack.run(); });
        VBox.setMargin(back, new Insets(0,0,20,0));

        if (isLive) {
            HBox liveBadge = new HBox(8);
            liveBadge.setAlignment(Pos.CENTER_LEFT);
            StackPane dot = new StackPane();
            Circle inner = new Circle(5, Color.WHITE);
            Circle outer = new Circle(9, Color.web("rgba(255,255,255,0.3)"));
            dot.getChildren().addAll(outer, inner);
            ScaleTransition pulse = new ScaleTransition(Duration.millis(800), outer);
            pulse.setFromX(1); pulse.setToX(1.5); pulse.setFromY(1); pulse.setToY(1.5);
            pulse.setAutoReverse(true); pulse.setCycleCount(Animation.INDEFINITE); pulse.play();
            Label liveLbl = UIFactory.boldLabel("LIVE NOW", "white", 12);
            liveBadge.getChildren().addAll(dot, liveLbl);
            VBox.setMargin(liveBadge, new Insets(0,0,8,0));
            header.getChildren().add(liveBadge);
        }

        Label title = new Label(session.subject());
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 26));
        title.setStyle("-fx-text-fill:white;");

        Label detail = new Label(session.date() + "  ·  " + session.time() + "  ·  " + session.students() + " students");
        detail.setFont(Font.font(13)); detail.setStyle("-fx-text-fill:rgba(255,255,255,0.75);");

        VBox.setMargin(title, new Insets(0,0,6,0));
        header.getChildren().addAll(back, title, detail);

        // Body card
        ScrollPane sp = new ScrollPane();
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(sp, Priority.ALWAYS);

        VBox card = new VBox(20);
        card.setPadding(new Insets(28, 24, 48, 24));
        card.setStyle("-fx-background-color:white;-fx-background-radius:28 28 0 0;");
        card.setTranslateY(-24);

        // Teacher row
        HBox teacherRow = new HBox(14);
        teacherRow.setAlignment(Pos.CENTER_LEFT);
        teacherRow.setPadding(new Insets(14, 16, 14, 16));
        teacherRow.setStyle("-fx-background-color:"+AppColors.MINT+";-fx-background-radius:16;");
        StackPane av = UIFactory.avatar(teacher.avatar(), teacher.color(), 46);
        VBox tInfo = new VBox(2);
        Label tName = UIFactory.boldLabel(teacher.name(), AppColors.GREEN, 14);
        Label tQual = new Label("🎓  " + teacher.qualified());
        tQual.setFont(Font.font(11)); tQual.setStyle("-fx-text-fill:"+AppColors.GREEN+";");
        HBox tStars = UIFactory.stars(teacher.rating());
        tInfo.getChildren().addAll(tName, tQual, tStars);
        teacherRow.getChildren().addAll(av, tInfo);

        // Session info grid
        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(12); infoGrid.setVgap(12);
        ColumnConstraints cc = new ColumnConstraints(); cc.setPercentWidth(50);
        infoGrid.getColumnConstraints().addAll(cc, cc);
        Object[][] info = {
            {"📅","Date",session.date()},{"🕐","Time",session.time()},
            {"👩‍🎓","Enrolled",session.students()+" students"},{"📚","Subject",session.subject()}
        };
        for (int i = 0; i < info.length; i++) {
            VBox tile = new VBox(4);
            tile.setPadding(new Insets(14));
            tile.setStyle("-fx-background-color:#F8F9FA;-fx-background-radius:14;");
            Label icon = new Label((String)info[i][0]); icon.setFont(Font.font(20));
            Label lbl  = UIFactory.subLabel((String)info[i][1], "#888", 11);
            Label val  = UIFactory.boldLabel(String.valueOf(info[i][2]), AppColors.NAVY, 13);
            tile.getChildren().addAll(icon, lbl, val);
            infoGrid.add(tile, i%2, i/2);
        }

        // Session description
        Label descTitle = UIFactory.heading("About This Session", 15);
        Label desc = new Label("In this session, we will cover quadratic equations, factorization techniques, and how to apply them to solve real-world problems. Students are encouraged to bring their exercise books.");
        desc.setFont(Font.font(13)); desc.setStyle("-fx-text-fill:#555;"); desc.setWrapText(true);
        desc.setLineSpacing(3);

        // Requirements
        Label reqTitle = UIFactory.heading("What You Need", 15);
        VBox reqList = new VBox(8);
        for (String r : new String[]{"📓  Exercise book and pen","🖩  Scientific calculator","📱  Stable internet connection"}) {
            Label item = new Label(r);
            item.setFont(Font.font(13)); item.setStyle("-fx-text-fill:#555;");
            reqList.getChildren().add(item);
        }

        // Action button
        Button joinBtn;
        if (isLive) {
            joinBtn = UIFactory.primaryBtn("🔴  Join Live Session Now", AppColors.CORAL, "white");
            joinBtn.setStyle(joinBtn.getStyle()+"-fx-effect:dropshadow(gaussian,rgba(232,83,58,0.5),20,0,0,6);");
            joinBtn.setOnAction(e -> AlertUtil.showInline(overlay, "Joining session...", AlertUtil.Type.INFO));
        } else {
            joinBtn = UIFactory.primaryBtn("📅  Add to My Schedule", AppColors.GREEN, "white");
            joinBtn.setOnAction(e -> AlertUtil.showInline(overlay, "Session added to your schedule!", AlertUtil.Type.SUCCESS));
        }

        card.getChildren().addAll(teacherRow, infoGrid, descTitle, desc, reqTitle, reqList, joinBtn);
        sp.setContent(card);
        root.getChildren().addAll(header, sp);
        overlay.getChildren().add(root);
        StackPane.setAlignment(root, Pos.TOP_LEFT);
        return overlay;
    }
}
