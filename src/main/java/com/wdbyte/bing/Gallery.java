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
        home.append(photo(latest, "100%", true)).append("\n\n<p align=\"center\"><strong>")
            .append(caption(latest)).append("</strong><br><sub>").append(latest.getDate());
        int credit = latest.getDesc().indexOf('©');
        if (credit >= 0) {
            home.append(" · ").append(escape(latest.getDesc().substring(credit).replaceFirst("[)）]\\s*$", "")));
        }
        home.append(" · ").append(download(latest)).append("</sub></p>\n\n")
            .append("<p align=\"center\"><a href=\"#recent\">最近更新</a>　")
            .append("<a href=\"#history\">历史上的今天</a>　<a href=\"#archive\">按月浏览</a></p>\n\n");

        int count = Math.min(30, sorted.size() - 1);
        home.append("<a id=\"recent\"></a>\n\n### 最近更新\n\n");
        gallery(home, sorted.subList(1, count + 1));

        List<Images> history = sorted.stream()
                .filter(i -> !i.getDate().startsWith(latest.getDate().substring(0, 4)))
                .filter(i -> i.getDate().endsWith(latest.getDate().substring(4)))
                .collect(Collectors.toList());
        home.append("<a id=\"history\"></a>\n\n### 历史上的今天\n\n");
        if (history.isEmpty()) {
            home.append("往年这一天还没有收录壁纸。\n\n");
        } else {
            gallery(home, history);
        }
        home.append("<a id=\"archive\"></a>\n\n### 按月浏览 · ").append(sorted.size()).append(" 张\n\n");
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
        home.append("[完整记录与版权](bing-wallpaper.md) · [更新状态](").append(ACTION).append(")\n");
        save(Paths.get("README.md"), home);
        for (int i = 0; i < keys.size(); i++) {
            YearMonth month = keys.get(i);
            String nav = "[返回首页](../../README.md) · [全部月份](../../README.md#archive)";
            if (i > 0) nav = "[← " + keys.get(i - 1) + "](../" + keys.get(i - 1).format(MONTH) + ".md) · " + nav;
            if (i + 1 < keys.size()) nav += " · [" + keys.get(i + 1) + " →](../" + keys.get(i + 1).format(MONTH) + ".md)";
            StringBuilder page = new StringBuilder("### ");
            page.append(month.getYear()).append(" 年 ").append(month.getMonthValue()).append(" 月 · ")
                .append(months.get(month).size()).append(" 张\n\n").append(nav).append("\n\n");
            gallery(page, months.get(month));
            page.append(nav).append("\n\n[完整记录与版权](../../bing-wallpaper.md)\n");
            save(Paths.get("archives", month.format(MONTH) + ".md"), page);
        }
    }

    private static void gallery(StringBuilder out, List<Images> images) {
        for (int start = 0; start < images.size(); start += 6) {
            int end = Math.min(start + 6, images.size());
            if (start > 0) {
                out.append("<details><summary>").append(images.get(start).getDate());
                if (end > start + 1) out.append(" 至 ").append(images.get(end - 1).getDate());
                out.append(" · ").append(end - start).append(" 张</summary>\n\n");
            }
            out.append("<table>\n");
            for (int i = start; i < end; i += 2) {
                out.append("<tr>\n");
                for (int j = i; j < Math.min(i + 2, end); j++) {
                    Images image = images.get(j);
                    boolean single = i + 1 == end;
                    out.append(single ? "<td colspan=\"2\"" : "<td width=\"50%\"")
                       .append(" align=\"center\" valign=\"top\">")
                       .append(photo(image, single ? "50%" : "100%", false))
                       .append("<br>").append(caption(image)).append("<br><sub>")
                       .append(image.getDate()).append(" · ").append(download(image)).append("</sub></td>\n");
                }
                out.append("</tr>\n");
            }
            out.append("</table>\n\n");
            if (start > 0) out.append("</details>\n\n");
        }
    }

    private static String photo(Images image, String width, boolean large) {
        String url = escape(image.getUrl());
        return "<a href=\"" + url + "\"><img width=\"" + width
                + "\" src=\"" + url + (large ? "&amp;w=1600" : "&amp;w=960&amp;h=540&amp;rs=1&amp;c=4")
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
