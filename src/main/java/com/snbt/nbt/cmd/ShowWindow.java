package com.snbt.nbt.cmd;

import javax.swing.*;
import java.util.Locale;

public class ShowWindow {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}

            String msg = resolveMessage();

            JOptionPane.showMessageDialog(
                    null,
                    msg,
                    "SNBT Modify CMD",
                    JOptionPane.INFORMATION_MESSAGE
            );
        });
    }
    private static String resolveMessage() {
        Locale locale = Locale.getDefault();
        String lang = locale.getLanguage().toLowerCase(Locale.ROOT);
        String country = locale.getCountry().toUpperCase(Locale.ROOT);
        if ("zh".equals(lang)) {
            return switch (country) {
                case "TW" -> "哼！笨蛋才會雙擊 jar 呢！\n我、我才不是特地跑出來提醒你的！\n只是剛好在旁邊而已……別、別誤會了啦！";
                case "HK", "MO" -> "哼！笨蛋先會雙擊 jar 呢！\n我、我先唔係特登走出嚟提你嘅！\n只係啱啱喺旁邊咋……唔、唔好誤會呀！";
                default -> "喵！笨蛋才会双击 jar 呢！\n哼，才、才不是特意跑出来提醒你的喵！\n只是刚好在旁边而已……别、别误会了啦喵～(哈气)";
            };
        }
        if ("ja".equals(lang)) {
            return "ニャ！jar をダブルクリックするなんてバカだニャ！\nべ、別にわざわざ注意しに来たわけじゃないニャ！\nたまたま近くにいただけニャ……か、勘違いしないでほしいニャ～(シャー)";
        }
        return "Hmph! Only a dummy would double-click a jar!\nI-It's not like I came all the way here to warn you!\nI just happened to be nearby, that's all... D-Don't get the wrong idea!";
    }
}