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
        home.append("![Bing 每日壁纸](assets/cover.svg)\n\n")
            .append("[按月浏览](#archive)　 / 　[完整记录与版权](bing-wallpaper.md)　 / 　")
            .append("共 ").append(sorted.size()).append(" 张\n\n")
            .append(photo(latest, true)).append("\n\n")
            .append("<h3>").append(caption(latest)).append("</h3>\n\n<sub>")
            .append(latest.getDate());
        int credit = latest.getDesc().indexOf('©');
        if (credit >= 0) {
            home.append(" · ").append(escape(latest.getDesc().substring(credit).replaceFirst("[)）]\\s*$", "")));
        }
        home.append("　 · 　").append(download(latest)).append("　 · 　<a href=\"")
            .append(escape(latest.getUrl())).append("\">查看原图</a></sub>\n\n");

        List<Images> history = sorted.stream()
                .filter(i -> !i.getDate().startsWith(latest.getDate().substring(0, 4)))
                .filter(i -> i.getDate().endsWith(latest.getDate().substring(4)))
                .collect(Collectors.toList());
        home.append("![历年今日](assets/history.svg)\n\n");
        if (history.isEmpty()) {
            home.append("往年这一天还没有收录壁纸。\n\n");
        } else {
            grid(home, history);
        }
        int count = Math.min(30, sorted.size() - 1);
        if (count > 0) {
            home.append("![近期影像](assets/recent.svg)\n\n");
            grid(home, sorted.subList(1, count + 1));
        }

        home.append("<a id=\"archive\"></a>\n\n![按月浏览](assets/archive.svg)\n\n");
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
        home.append("[![每日更新状态](").append(ACTION).append("/badge.svg)](").append(ACTION).append(")\n");
        save(Paths.get("README.md"), home);
        for (int i = 0; i < keys.size(); i++) {
            YearMonth month = keys.get(i);
            String nav = "[返回首页](../../README.md) · [全部月份](../../README.md#archive)";
            if (i > 0) nav = "[← " + keys.get(i - 1) + "](../" + keys.get(i - 1).format(MONTH) + ".md) · " + nav;
            if (i + 1 < keys.size()) nav += " · [" + keys.get(i + 1) + " →](../" + keys.get(i + 1).format(MONTH) + ".md)";
            StringBuilder page = new StringBuilder("[![Bing 每日壁纸](../../assets/cover.svg)](../../README.md)\n\n### ");
            page.append(month.getYear()).append(" 年 ").append(month.getMonthValue()).append(" 月 · ")
                .append(months.get(month).size()).append(" 张\n\n").append(nav).append("\n\n");
            grid(page, months.get(month));
            page.append(nav).append("\n\n[完整记录与版权](../../bing-wallpaper.md)\n");
            save(Paths.get("archives", month.format(MONTH) + ".md"), page);
        }
    }

    private static void grid(StringBuilder out, List<Images> images) {
        // Lead with one wide image for odd counts, then pair the remaining photos.
        for (int i = 0; i < images.size();) {
            boolean wide = (images.size() - i) % 2 != 0;
            int end = i + (wide ? 1 : 2);
            out.append("<p>").append(photo(images.get(i), wide));
            if (!wide) out.append(" ").append(photo(images.get(i + 1), false));
            for (int j = i; j < end; j++) {
                Images image = images.get(j);
                out.append("<br><sub>").append(wide ? "" : (j == i ? "左　" : "右　")).append(image.getDate()).append("　")
                   .append(download(image)).append("</sub>　").append(caption(image));
            }
            out.append("</p>\n\n");
            i = end;
        }
    }

    private static String photo(Images image, boolean large) {
        String url = escape(image.getUrl());
        String size = large ? "&amp;w=1200" : "&amp;w=720&amp;h=405&amp;rs=1&amp;c=4";
        return "<a href=\"" + url + "\"><img width=\"" + (large ? "100%" : "49%") + "\" src=\"" + url + size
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
