/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2026 Technische Universität Dresden - Andreas Hauffe
 * 
 *  This file is part of eLamX².
 *
 *  eLamX² is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  eLamX² is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with eLamX².  If not, see <http://www.gnu.org/licenses/>.
 */
package de.elamx.welcome.feed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.junit.Test;
import org.openide.modules.Places;
import org.xml.sax.SAXException;

public class RSSFeedTest {

    private static final String FEED = "<rss><channel><item><title>Neu</title><link>https://example.org/1</link></item></channel></rss>";

    /** Antwort ohne Netz. */
    private static class Response extends HttpURLConnection {

        private final int code;
        private final String body;
        private final String location;
        private String condition;

        Response(int code, String body, String location) {
            super(null);
            this.code = code;
            this.body = body;
            this.location = location;
        }

        @Override
        public void addRequestProperty(String key, String value) {
            condition = value;
        }

        @Override
        public void connect() {
            assertTrue(getConnectTimeout() > 0 && getReadTimeout() > 0);
        }

        @Override
        public int getResponseCode() {
            return code;
        }

        @Override
        public String getHeaderField(String name) {
            return "Location".equals(name) ? location : "Last-Modified".equals(name) ? "gestern" : null;
        }

        @Override
        public InputStream getInputStream() {
            return new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public void disconnect() {
        }

        @Override
        public boolean usingProxy() {
            return false;
        }
    }

    private final Deque<Response> responses = new ArrayDeque<>();
    private final List<String> urls = new ArrayList<>();

    private RSSFeed createFeed(String url, Response... answers) {
        responses.addAll(List.of(answers));
        return new RSSFeed(url, false) {
            @Override
            protected HttpURLConnection openConnection(URL u) throws IOException {
                urls.add(u.toString());
                return responses.size() > 1 ? responses.remove() : responses.element();
            }
        };
    }

    @Test
    public void onlyCompleteFeedsAreCached() throws Exception {
        String url = "https://example.org/unvollstaendig";
        assertThrows(SAXException.class, () -> createFeed(url, new Response(200, FEED.substring(0, 80), null)).buildItemList());
        responses.clear();
        Response complete = new Response(200, FEED, null);
        assertEquals("Neu", createFeed(url, complete).buildItemList().get(0).title);
        assertEquals(null, complete.condition);
        responses.clear();
        Response unchanged = new Response(304, "", null);
        assertEquals("Neu", createFeed(url, unchanged).buildItemList().get(0).title);
        assertEquals("gestern", unchanged.condition);
    }

    @Test
    public void damagedCopiesAreLoadedAgain() throws Exception {
        String url = "https://example.org/beschaedigt";
        createFeed(url, new Response(200, FEED, null)).buildItemList();
        Files.writeString(Places.getCacheSubfile("welcome/example.org/beschaedigt").toPath(), "<rss>");
        responses.clear();
        Response again = new Response(200, FEED, null);
        assertEquals(1, createFeed(url, new Response(304, "", null), again).buildItemList().size());
        assertEquals(null, again.condition);
    }

    @Test
    public void redirectionsAreLimited() throws Exception {
        assertEquals(1, createFeed("http://example.org/alt/feed", new Response(302, "", "https://example.org/a"), new Response(301, "", "neu"),
                new Response(200, FEED, null)).buildItemList().size());
        assertEquals(List.of("http://example.org/alt/feed", "https://example.org/a", "https://example.org/neu"), urls);
        urls.clear();
        responses.clear();
        assertThrows(IOException.class, () -> createFeed("https://example.org/kreis", new Response(302, "", "https://example.org/kreis")).buildItemList());
        assertEquals(6, urls.size());
    }

    /** GitHub führt auch Nightly und Update-Pakete als Releases. */
    @Test
    public void onlyVersionsAreNews() throws Exception {
        StringBuilder feed = new StringBuilder("<feed xmlns=\"http://www.w3.org/2005/Atom\">");
        for (String tag : List.of("v3.2.0", "updates-3.2.0", "nightly", "v3.1.0")) {
            feed.append("<entry><link href=\"https://github.com/AndiMb/eLamX2/releases/tag/").append(tag).append("\"/><title>").append(tag).append("</title></entry>");
        }
        feed.append("</feed>");
        List<String> titles = new ArrayList<>();
        createFeed("https://example.org/releases", new Response(200, feed.toString(), null)).buildItemList().forEach(item -> titles.add(item.title));
        assertEquals(List.of("v3.2.0", "v3.1.0"), titles);
    }
}
