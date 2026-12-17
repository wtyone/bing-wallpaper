package com.wdbyte.bing;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

final class Gallery {
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("uuuu/MM");

    private Gallery() {}

    static void write(List<Images> images) throws IOException {
        List<Images> sorted = new ArrayList<>(images);
        sorted.sort(Comparator.comparing(Images::getDate).reversed());
        Images latest = sorted.get(0);
        Map<YearMonth, List<Images>> months = sorted.stream().collect(Collectors.groupingBy(
                image -> YearMonth.parse(image.getDate().substring(0, 7)), TreeMap::new, Collectors.toList()));
        List<YearMonth> keys = new ArrayList<>(months.keySet());
        StringBuilder home = new StringBuilder();
        home.append("### 今日更新\n\n").append(photo(latest, true)).append("\n\n<p align=\"center\">")
            .append(caption(latest)).append("<br><sub>").append(latest.getDate())
            .append(" · ").append(download(latest)).append("</sub></p>\n\n")
            .append("<p align=\"center\"><a href=\"#history\">历史上的今天</a>　")
            .append("<a href=\"#recent\">最近更新</a>　<a href=\"#archive\">按月浏览</a></p>\n\n");

        List<Images> history = sorted.stream()
                .filter(i -> !i.getDate().startsWith(latest.getDate().substring(0, 4)))
                .filter(i -> i.getDate().endsWith(latest.getDate().substring(4)))
                .collect(Collectors.toList());
        home.append("<a id=\"history\"></a>\n\n### 历史上的今天\n\n");
        if (history.isEmpty()) {
            home.append("往年这一天还没有收录壁纸。\n\n");
        } else {
            gallery(home, history, 3);
        }

        // The cover already shows the latest day of the 30-day window.
        LocalDate firstDay = LocalDate.parse(latest.getDate()).minusDays(29);
        List<Images> recent = sorted.stream().skip(1)
                .filter(i -> !LocalDate.parse(i.getDate()).isBefore(firstDay))
                .collect(Collectors.toList());
        home.append("<a id=\"recent\"></a>\n\n### 最近更新\n\n");
        if (recent.isEmpty()) {
            home.append("暂无其他更新。\n\n");
        } else {
            gallery(home, recent, 3);
        }

        home.append("<a id=\"archive\"></a>\n\n### 按月浏览 · ").append(sorted.size()).append(" 张\n\n");
        for (int year = keys.get(keys.size() - 1).getYear(); year >= keys.get(0).getYear(); year--) {
            int total = 0;
            List<String> links = new ArrayList<>();
            for (int m = 1; m <= 12; m++) {
                YearMonth month = YearMonth.of(year, m);
                if (months.containsKey(month)) {
                    total += months.get(month).size();
                    links.add("<a href=\"archives/" + month.format(MONTH) + ".md\">" + m + " 月</a>");
                }
            }
            if (total > 0) {
                home.append("**").append(year).append(" 年 · ").append(total).append(" 张**\n\n");
                home.append(String.join(" · ", links)).append("\n\n");
            }
        }
        home.append("[壁纸索引](bing-wallpaper.md)\n");
        save(Paths.get("README.md"), home);
        for (int i = 0; i < keys.size(); i++) {
            YearMonth month = keys.get(i);
            String nav = "[返回首页](../../README.md) · [全部月份](../../README.md#archive)";
            if (i > 0) nav = "[← " + keys.get(i - 1) + "](../" + keys.get(i - 1).format(MONTH) + ".md) · " + nav;
            if (i + 1 < keys.size()) nav += " · [" + keys.get(i + 1) + " →](../" + keys.get(i + 1).format(MONTH) + ".md)";
            StringBuilder page = new StringBuilder("### ");
            page.append(month.getYear()).append(" 年 ").append(month.getMonthValue()).append(" 月 · ")
                .append(months.get(month).size()).append(" 张\n\n").append(nav).append("\n\n");
            gallery(page, months.get(month), 3);
            page.append(nav).append("\n\n[壁纸索引](../../bing-wallpaper.md)\n");
            save(Paths.get("archives", month.format(MONTH) + ".md"), page);
        }
    }

    private static void gallery(StringBuilder out, List<Images> images, int columns) {
        List<String> cells = new ArrayList<>();
        for (Images image : images) {
            cells.add(photo(image, false) + "<br>" + caption(image) + "<br><sub>"
                    + image.getDate() + " · " + download(image) + "</sub>");
        }
        table(out, cells, columns);
    }

    private static void table(StringBuilder out, List<String> cells, int columns) {
        out.append("<table>\n");
        for (int i = 0; i < cells.size(); i += columns) {
            out.append("<tr>\n");
            for (int j = i; j < i + columns; j++) {
                out.append("<td align=\"center\" valign=\"top\" width=\"").append(100 / columns)
                   .append("%\">").append(j < cells.size() ? cells.get(j) : "").append("</td>\n");
            }
            out.append("</tr>\n");
        }
        out.append("</table>\n\n");
    }

    private static String photo(Images image, boolean large) {
        String url = escape(image.getUrl());
        return "<a href=\"" + url + "\"><img width=\"100%\" src=\"" + url
                + (large ? "&amp;w=1600" : "&amp;w=960&amp;h=540&amp;rs=1&amp;c=4")
                + "\" alt=\"" + caption(image) + "\"></a>";
    }

    private static String download(Images image) {
        return "<a href=\"" + escape(image.getUrl()) + "&amp;download=Bing-" + image.getDate() + ".jpg\">下载 4K</a>";
    }

    private static String caption(Images image) {
        return escape(image.getDesc().replace(" (\uFFFD\uFFFD ", " (© "));
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static void save(Path path, StringBuilder text) throws IOException {
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        Files.write(path, text.toString().getBytes(StandardCharsets.UTF_8));
    }
}
