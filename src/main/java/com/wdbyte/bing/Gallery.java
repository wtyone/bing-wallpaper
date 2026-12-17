package com.wdbyte.bing;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

final class Gallery {
    private static final String ACTION = "https://github.com/wtyone/Bing-Wallpaper/actions/workflows/daily.yml";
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
        home.append("<h1 align=\"center\">Bing 每日壁纸</h1>\n\n")
            .append("<p align=\"center\"><a href=\"").append(ACTION).append("\"><img src=\"")
            .append(ACTION).append("/badge.svg\" alt=\"每日更新状态\"></a> ")
            .append("<img src=\"https://img.shields.io/badge/4K-UHD-12665B\" alt=\"4K UHD\"> ")
            .append("<img src=\"https://img.shields.io/badge/收录-").append(sorted.size())
            .append("_张-315B80\" alt=\"收录 ").append(sorted.size()).append(" 张\"></p>\n\n")
            .append("<p align=\"center\"><a href=\"#archive\">按月浏览</a> · ")
            .append("<a href=\"bing-wallpaper.md\">完整记录与版权</a></p>\n\n")
            .append("## 今日壁纸\n\n<p align=\"center\">").append(photo(latest, true))
            .append("<br><strong>").append(caption(latest)).append("</strong><br>")
            .append(latest.getDate());
        int credit = latest.getDesc().indexOf('©');
        if (credit >= 0) {
            home.append(" · ").append(escape(latest.getDesc().substring(credit).replaceFirst("[)）]\\s*$", "")));
        }
        home.append("<br>").append(download(latest)).append(" · <a href=\"")
            .append(escape(latest.getUrl())).append("\">查看原图</a></p>\n\n");

        List<Images> history = sorted.stream()
                .filter(i -> !i.getDate().startsWith(latest.getDate().substring(0, 4)))
                .filter(i -> i.getDate().endsWith(latest.getDate().substring(4)))
                .collect(Collectors.toList());
        home.append("## 历史上的今天 · ").append(latest.getDate().substring(5).replace("-", " 月 ")).append(" 日\n\n");
        if (history.isEmpty()) {
            home.append("往年这一天还没有收录壁纸。\n\n");
        } else {
            grid(home, history);
        }
        int count = Math.min(30, sorted.size() - 1);
        if (count > 0) {
            home.append("## 最近 ").append(count).append(" 张\n\n");
            grid(home, sorted.subList(1, count + 1));
        }

        home.append("<a id=\"archive\"></a>\n\n## 按月浏览\n\n");
        for (int year = keys.get(keys.size() - 1).getYear(); year >= keys.get(0).getYear(); year--) {
            int total = 0;
            List<String> links = new ArrayList<>();
            for (int m = 1; m <= 12; m++) {
                YearMonth month = YearMonth.of(year, m);
                if (months.containsKey(month)) {
                    total += months.get(month).size();
                    links.add("[" + m + " 月](archives/" + month.format(MONTH) + ".md)");
                }
            }
            if (total > 0) {
                home.append("**").append(year).append(" 年 · ").append(total).append(" 张**  \n")
                    .append(String.join(" · ", links)).append("\n\n");
            }
        }
        save(Paths.get("README.md"), home);
        for (int i = 0; i < keys.size(); i++) {
            YearMonth month = keys.get(i);
            String nav = "[返回首页](../../README.md) · [全部月份](../../README.md#archive)";
            if (i > 0) nav = "[← " + keys.get(i - 1) + "](../" + keys.get(i - 1).format(MONTH) + ".md) · " + nav;
            if (i + 1 < keys.size()) nav += " · [" + keys.get(i + 1) + " →](../" + keys.get(i + 1).format(MONTH) + ".md)";
            StringBuilder page = new StringBuilder("# Bing 每日壁纸 · ");
            page.append(month.getYear()).append(" 年 ").append(month.getMonthValue()).append(" 月 · ")
                .append(months.get(month).size()).append(" 张\n\n").append(nav).append("\n\n");
            grid(page, months.get(month));
            page.append(nav).append("\n\n[完整记录与版权](../../bing-wallpaper.md)\n");
            save(Paths.get("archives", month.format(MONTH) + ".md"), page);
        }
    }

    private static void grid(StringBuilder out, List<Images> images) {
        out.append("<table>\n");
        for (int i = 0; i < images.size(); i += 3) {
            out.append("<tr>\n");
            for (int j = i; j < i + 3; j++) {
                out.append("<td width=\"33%\" align=\"center\" valign=\"top\">");
                if (j < images.size()) {
                    Images image = images.get(j);
                    out.append(photo(image, false)).append("<br><strong>").append(caption(image))
                       .append("</strong><br>").append(image.getDate()).append(" · ").append(download(image));
                }
                out.append("</td>\n");
            }
            out.append("</tr>\n");
        }
        out.append("</table>\n\n");
    }

    private static String photo(Images image, boolean large) {
        String url = escape(image.getUrl());
        String size = large ? "&amp;w=1200" : "&amp;w=384&amp;h=216&amp;rs=1&amp;c=4";
        return "<a href=\"" + url + "\"><img width=\"100%\" src=\"" + url + size
                + "\" alt=\"" + caption(image) + "\"></a>";
    }

    private static String download(Images image) {
        return "<a href=\"" + escape(image.getUrl()) + "&amp;download=Bing-" + image.getDate() + ".jpg\">下载 4K</a>";
    }

    private static String caption(Images image) {
        return escape(image.getDesc().replaceFirst("\\s*[(（]\\s*(?:©|\\x{FFFD}+).*$", ""));
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static void save(Path path, StringBuilder text) throws IOException {
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        Files.write(path, text.toString().getBytes(StandardCharsets.UTF_8));
    }
}
