package com.edulinkgh.models;

import java.util.Arrays;
import java.util.List;

public class AppData {

    public record Teacher(int id, String name, String subject, String level,
                          double rating, int reviews, int sessions,
                          int earnings, String qualified, String avatar, String color) {}

    public record Session(int id, String subject, String teacher,
                          String time, String date, int students, String status) {}

    public record AdminStat(String label, String value, String change, String icon) {}

    public record Subject(String name, String teacher, int progress, String nextClass, String color) {}

    // ── Static mock data ──────────────────────────────────────────────────────

    public static final List<Teacher> TEACHERS = Arrays.asList(
        new Teacher(1,"Abena Mensah","Mathematics","JHS/SHS",4.8,124,312,4820,"BSc Mathematics, UCC","AM","#1A7A4A"),
        new Teacher(2,"Kwame Asante","Science","Primary/JHS",4.6,89,201,3100,"BSc Education (Science), UG","KA","#3BA8D8"),
        new Teacher(3,"Ama Osei","English","Primary",4.9,203,440,6750,"BA English, KNUST","AO","#E8533A"),
        new Teacher(4,"Kofi Boateng","Social Studies","JHS",4.3,55,130,1980,"BA Social Studies, UDS","KB","#F5A623")
    );

    public static final List<Session> SESSIONS = Arrays.asList(
        new Session(1,"Mathematics","Abena Mensah","3:00 PM","Today",14,"live"),
        new Session(2,"English Language","Ama Osei","5:00 PM","Today",22,"upcoming"),
        new Session(3,"Integrated Science","Kwame Asante","10:00 AM","Tomorrow",18,"upcoming"),
        new Session(4,"Social Studies","Kofi Boateng","2:00 PM","Tomorrow",9,"upcoming")
    );

    public static final List<AdminStat> ADMIN_STATS = Arrays.asList(
        new AdminStat("Total Students","4,821","+12%","👩‍🎓"),
        new AdminStat("Active Teachers","138","+5%","👨‍🏫"),
        new AdminStat("Sessions Today","67","+8%","📡"),
        new AdminStat("Revenue (GHC)","28,430","+21%","💳")
    );

    public static final List<Subject> STUDENT_SUBJECTS = Arrays.asList(
        new Subject("Mathematics","Abena Mensah",78,"Today 3PM","#1A7A4A"),
        new Subject("English","Ama Osei",91,"Today 5PM","#3BA8D8"),
        new Subject("Science","Kwame Asante",64,"Tomorrow","#E8533A")
    );
}
