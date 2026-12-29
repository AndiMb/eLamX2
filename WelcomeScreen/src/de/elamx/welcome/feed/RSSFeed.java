/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package de.elamx.welcome.feed;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.Preferences;
import java.util.zip.GZIPInputStream;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.xml.parsers.ParserConfigurationException;
import org.openide.awt.Mnemonics;
import org.openide.modules.Places;
import org.openide.util.NbPreferences;
import org.openide.util.RequestProcessor;
import org.openide.util.WeakListeners;
import org.openide.windows.WindowManager;
import org.openide.xml.XMLUtil;
import org.w3c.dom.Node;
import org.xml.sax.Attributes;
import org.xml.sax.ContentHandler;
import org.xml.sax.InputSource;
import org.xml.sax.Locator;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;

public class RSSFeed extends JPanel implements Constants, PropertyChangeListener {
    
    private String url;
    
    private boolean showProxyButton = true;

    private RequestProcessor.Task reloadTimer;
    protected long lastReload = 0;

    public static final String FEED_CONTENT_PROPERTY = "feedContent";
    
    private static DateFormat parsingDateFormat = new SimpleDateFormat( "EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH ); // NOI18N
    private static DateFormat parsingDateFormatShort = new SimpleDateFormat( "EEE, dd MMM yyyy", Locale.ENGLISH ); // NOI18N
    private static DateFormat parsingDateFormatLong = new SimpleDateFormat( "yyyy-MM-dd'T'HH:mm:ss", Locale.ENGLISH ); // NOI18N
    private static DateFormat printingDateFormatShort = DateFormat.getDateInstance( DateFormat.SHORT );
    
    private final Logger LOGGER = Logger.getLogger( RSSFeed.class.getName() );
    
    private int maxDescriptionChars = -1;

    private static final int TIMEOUT_MILLIS = 15000;
    private static final int MAX_REDIRECTS = 5;

    private static final RequestProcessor RP = new RequestProcessor("StartPage"); //NOI18N


    /** Returns file for caching of content. 
     * Enclosing folder is created if it does not exist yet.
     */
    private static File initCacheStore(String path) throws IOException {
        File cacheStore = Places.getCacheSubfile("welcome/" + path); // NOI18N
        cacheStore.createNewFile();
        return cacheStore;
    }
    
    @SuppressWarnings("this-escape")
    public RSSFeed( String url, boolean showProxyButton ) {
        super( new BorderLayout() );
        setOpaque(false);
        this.url = url;
        this.showProxyButton = showProxyButton;
        setBorder(null);

        add( buildContentLoadingLabel(), BorderLayout.CENTER );
        
        HttpProxySettings.getDefault().addPropertyChangeListener( WeakListeners.propertyChange( this, HttpProxySettings.getDefault() ) );
    }
    
    public RSSFeed( boolean showProxyButton ) {
        this( null, showProxyButton );
    }
    
    public void setContent( Component content ) {
        removeAll();
        Dimension d = new Dimension();
        add( content, BorderLayout.CENTER );
        firePropertyChange( FEED_CONTENT_PROPERTY, null, content );
        revalidate();
        invalidate();
        repaint();
    }

    public Component getContent() {
        return this;
    }

    public void reload() {
        new Reload().start();
    }
    
    protected int getMaxItemCount() {
        return 5;
    }

    /** Geladener Inhalt; mit {@code lastModified} darf er in den Zwischenspeicher. */
    private static class Content {
        private final String path;
        private final byte[] data;
        private final boolean cached;
        private final String lastModified;

        Content( String path, byte[] data, boolean cached, String lastModified ) {
            this.path = path;
            this.data = data;
            this.cached = cached;
            this.lastModified = lastModified;
        }
    }

    protected List<FeedItem> buildItemList() throws SAXException, ParserConfigurationException, IOException {
        Content content = load( URI.create(url) );
        List<FeedItem> items;
        try {
            items = parse( content.data );
        } catch( SAXException e ) {
            clearCache( content.path );
            if( !content.cached ) {
                throw e;
            }
            // Die gespeicherte Kopie ist beschädigt, also vom Server holen
            content = load( URI.create(url) );
            items = parse( content.data );
        }
        // Erst jetzt steht fest, dass der Inhalt vollständig ist
        if( !content.cached && null != content.lastModified ) {
            Files.write( initCacheStore(content.path).toPath(), content.data );
            NbPreferences.forModule( RSSFeed.class ).put( content.path, content.lastModified );
        }
        return items;
    }

    private List<FeedItem> parse( byte[] data ) throws SAXException, IOException {
        XMLReader reader = XMLUtil.createXMLReader( false, true );
        FeedHandler handler = new FeedHandler( getMaxItemCount() );
        reader.setContentHandler( handler );
        reader.setEntityResolver( new RSSEntityResolver() );
        reader.setErrorHandler( new ErrorCatcher() );
        reader.parse( new InputSource( new ByteArrayInputStream(data) ) );
        return handler.getItemList();
    }

    private static void clearCache( String path ) throws IOException {
        NbPreferences.forModule( RSSFeed.class ).remove( path );
        Files.deleteIfExists( initCacheStore(path).toPath() );
    }

    protected final String url2path( URL u ) {
        StringBuilder pathSB = new StringBuilder(u.getHost());
        if (u.getPort() != -1) {
            pathSB.append(u.getPort());
        }
        pathSB.append(u.getPath());
        if( null != u.getQuery() )
            pathSB.append(u.getQuery());
        return pathSB.toString();
    }
    
    protected HttpURLConnection openConnection( URL u ) throws IOException {
        return (HttpURLConnection) u.openConnection();
    }

    /** Searches either for localy cached copy of URL content of original.
     */
    private Content load( URI uri ) throws IOException {
        for( int ii = 0; ii <= MAX_REDIRECTS; ii++ ) {
            URL u = uri.toURL();
            HttpURLConnection httpCon = openConnection( u );
            httpCon.setUseCaches( true );
            httpCon.setInstanceFollowRedirects( false );
            httpCon.setConnectTimeout( TIMEOUT_MILLIS );
            httpCon.setReadTimeout( TIMEOUT_MILLIS );
            httpCon.setRequestProperty( "Accept-Encoding", "gzip, deflate" );     // NOI18N

            Preferences prefs = NbPreferences.forModule( RSSFeed.class );
            String path = url2path( u );
            String lastModified = prefs.get( path, null );
            if( lastModified != null ) {
                httpCon.addRequestProperty("If-Modified-Since",lastModified); // NOI18N
            }

            httpCon.connect();
            switch( httpCon.getResponseCode() ) {
                case HttpURLConnection.HTTP_NOT_MODIFIED:
                    //if it returns Not modified then we already have the content, return
                    //disconnect() should only be used when you won't
                    //connect to the same site in a while,
                    //since it disconnects the socket. Only losing
                    //the stream on an HTTP 1.1 connection will
                    //maintain the connection waiting and be
                    //faster the next time around
                    File cacheFile = initCacheStore(path);
                    LOGGER.log(Level.FINE, "Reading content of {0} from {1}", //NOI18N
                            new Object[] {u.toString(), cacheFile.getAbsolutePath()});
                    return new Content( path, Files.readAllBytes(cacheFile.toPath()), true, null );
                case HttpURLConnection.HTTP_MOVED_PERM:
                case HttpURLConnection.HTTP_MOVED_TEMP:
                case HttpURLConnection.HTTP_SEE_OTHER:
                case 307:
                case 308:
                    String newUrl = httpCon.getHeaderField( "Location"); //NOI18N
                    if( null == newUrl || newUrl.isEmpty() ) {
                        throw new IOException( "Invalid redirection" ); //NOI18N
                    }
                    uri = uri.resolve( newUrl );
                    break;
                default:
                    LOGGER.log( Level.FINE, "Reading {0} from original source and caching", url ); //NOI18N
                    try( InputStream is = decode( httpCon ) ) {
                        return new Content( path, is.readAllBytes(), false, httpCon.getHeaderField("Last-Modified") ); //NOI18N
                    }
            }
        }
        throw new IOException( "Too many redirections" ); //NOI18N
    }

    private InputStream decode( HttpURLConnection httpCon ) throws IOException {
        //obtain the encoding returned by the server
        String encoding = httpCon.getContentEncoding();
        LOGGER.log(Level.FINER, "Connection encoding: {0}", encoding); //NOI18N

        LOGGER.log(Level.FINER, "ETag: {0}", httpCon.getHeaderField("ETag")); //NOI18N

        if ("gzip".equalsIgnoreCase(encoding)) { //NOI18N
            return new GZIPInputStream(httpCon.getInputStream());
        }
        if ("deflate".equalsIgnoreCase(encoding)) { //NOI18N
            return new InflaterInputStream(httpCon.getInputStream(), new Inflater(true));
        }
        return httpCon.getInputStream();
    }
    
        /** Inner class error catcher for handling SAXParseExceptions */
    static class ErrorCatcher implements org.xml.sax.ErrorHandler {
        private void message(Level level, org.xml.sax.SAXParseException e) {
            Logger l = Logger.getLogger(RSSFeed.class.getName());
            l.log(level, "Line number:"+e.getLineNumber()); //NOI18N
            l.log(level, "Column number:"+e.getColumnNumber()); //NOI18N
            l.log(level, "Public ID:"+e.getPublicId()); //NOI18N
            l.log(level, "System ID:"+e.getSystemId()); //NOI18N
            l.log(level, "Error message:"+e.getMessage()); //NOI18N
        }
        
        @Override
        public void error(org.xml.sax.SAXParseException e) {
            message(Level.SEVERE, e); //NOI18N
        }
        
        @Override
        public void warning(org.xml.sax.SAXParseException e) {
            message(Level.WARNING,e); //NOI18N
        }
        
        @Override
        public void fatalError(org.xml.sax.SAXParseException e) {
            message(Level.SEVERE,e); //NOI18N
        }
    } //end of inner class ErrorCatcher

    private class Reload extends Thread {
        @Override
        public void run() {
            try {
                lastReload = System.currentTimeMillis();
//                System.err.println("reloading: " + lastReload + "url=" + url);

                List<FeedItem> itemList = buildItemList();
                SwingUtilities.invokeLater( () -> {
                    setContent( buildContentPanel( itemList ) );
                    //schedule feed reload
                    reloadTimer = RP.post( this, RSS_FEED_TIMER_RELOAD_MILLIS );
                } );
            } catch( IOException ioE ) {
                LOGGER.log( Level.INFO, url, ioE );
                SwingUtilities.invokeLater( () -> setContent( buildProxyPanel() ) );
            } catch( Exception e ) {
                LOGGER.log( Level.INFO, url, e );
                SwingUtilities.invokeLater( () -> {
                    // cancel the feed loading task if there is a parse exception
                    stopReloading();
                    setContent( buildErrorLabel() );
                } );
            }
        }
    }

    private JPanel buildContentPanel( List<FeedItem> itemList ) {
        JPanel contentPanel = new JPanel( new GridBagLayout() );
        contentPanel.setOpaque( false );
        int contentRow = 0;

        Component header = getContentHeader();
        if( null != header ) {
            contentPanel.add( header, new GridBagConstraints(0,contentRow++,1,1,0.0,0.0,
                        GridBagConstraints.CENTER,GridBagConstraints.BOTH,
                        new Insets(0,0,0,0),0,0 ) );
        }

        for( int i=0; i<Math.min(itemList.size(), getMaxItemCount()); i++ ) {
            FeedItem item = itemList.get(i);

            if( null != item.title && null != item.link ) {
                
                Component comp = createFeedItemComponent( item );

                contentPanel.add( comp, new GridBagConstraints(0,contentRow++,1,1,1.0,0.0,
                        GridBagConstraints.NORTHWEST,GridBagConstraints.BOTH,
                        new Insets(contentRow==1 ? 0/*UNDER_HEADER_MARGIN*/ : 0,0,16,0),0,0 ) );
            }
        }
        contentPanel.add( new JLabel(), new GridBagConstraints(0,contentRow++,1,1,0.0,1.0,
                        GridBagConstraints.CENTER,GridBagConstraints.VERTICAL,new Insets(0,0,0,0),0,0 ) );
        return contentPanel;
    }

    protected Component createFeedItemComponent( FeedItem item ) {
        JPanel panel = new JPanel( new GridBagLayout() );
        panel.setOpaque( false );
        int row = 0;
        if( item.dateTime != null) {
            JLabel label = new JLabel();
            label.setFont( RSS_DESCRIPTION_FONT );
            label.setForeground( Utils.getRssDateColor() );
            label.setText( formatDateTime( item.dateTime ) );
            panel.add( label, new GridBagConstraints(2,row,1,1,0.0,0.0,
                    GridBagConstraints.EAST,GridBagConstraints.NONE,
                    new Insets(0,TEXT_INSETS_LEFT+5,2,TEXT_INSETS_RIGHT),0,0 ) );
        }

        WebLink linkButton = new WebLink( stripHtml(item.title), item.link,
                Utils.getRssHeaderColor(), false );
        linkButton.getAccessibleContext().setAccessibleName( 
                "Web link to " +  item.title ); //NOI18N
        linkButton.getAccessibleContext().setAccessibleDescription( 
                "Web link to " + item.link ); //NOI18N
        linkButton.setFont( BUTTON_FONT );
        panel.add( linkButton, new GridBagConstraints(0,row++,1,1,1.0,0.0,
                GridBagConstraints.WEST,GridBagConstraints.NONE,
                new Insets(0,0,2,TEXT_INSETS_RIGHT),0,0 ) );


        if (item.description != null) {
            JLabel label = new JLabel("<html>" + trimHtml(item.description) );
            label.setFont( RSS_DESCRIPTION_FONT );
            label.setForeground(Utils.getRssDetailsColor());
            panel.add( label, new GridBagConstraints(0,row++,4,1,0.0,0.0,
                    GridBagConstraints.WEST,GridBagConstraints.HORIZONTAL,
                    new Insets(0,0,0,TEXT_INSETS_RIGHT),0,0 ) );
        }
        return panel;
    }

    protected static String getTextContent(Node node) {
        Node child = node.getFirstChild();
        if( null == child )
            return null;
        
        return child.getNodeValue();
    }

    protected String formatDateTime( String strDateTime ) {
        try {
            Date date = parsingDateFormat.parse( strDateTime );
            return printingDateFormatShort.format( date );
        } catch( NumberFormatException nfE ) {
            //ignore
        } catch( ParseException pE ) {
            try {
                Date date = parsingDateFormatShort.parse( strDateTime );
                return printingDateFormatShort.format( date );
            } catch( NumberFormatException nfE ) {
                //ignore
            } catch( ParseException otherPE ) {
                try {
                    Date date = parsingDateFormatLong.parse( strDateTime );
                    return printingDateFormatShort.format( date );
                } catch( NumberFormatException nfE ) {
                    //ignore
                } catch( ParseException e ) {
                    //ignore
                }
            }
        }
        return strDateTime;
    }
    
    private static final long serialVersionUID = 1L; 
    
    @Override
    public void removeNotify() {
        stopReloading();
        maxDescriptionChars = -1;
        super.removeNotify();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        getMaxDecsriptionLength();
        WindowManager.getDefault().invokeWhenUIReady( new Runnable() {
            @Override
            public void run() {
                startReloading();
            }
        });
    }

    protected void startReloading() {
        if( null == reloadTimer && !Boolean.getBoolean("netbeans.full.hack")) {
            if( System.currentTimeMillis() - lastReload >= RSS_FEED_TIMER_RELOAD_MILLIS ) {
                reload();
            } else {
                reloadTimer = RP.post( new Reload(),
                        Math.max(1, (int)(RSS_FEED_TIMER_RELOAD_MILLIS - (System.currentTimeMillis() - lastReload))) );
            }
        }
    }
    
    protected void stopReloading() {
        if( null != reloadTimer ) {
            reloadTimer.cancel();
            reloadTimer = null;
        }
    }
    
    private String trimHtml( String htmlSnippet ) {
        String res = stripHtml(htmlSnippet);
        int maxLen = getMaxDecsriptionLength();
        if( maxLen > 0 && res.length() > maxLen ) {
            res = res.substring( 0, maxLen ) + "..."; // NOI18N
        }
        return res;
    }
    
    private String stripHtml( String htmlSnippet ) {
        String res = htmlSnippet.replaceAll( "<[^>]*>", "" ); // NOI18N // NOI18N
        res = res.replaceAll( "&nbsp;", " " ); // NOI18N // NOI18N
        return res.trim();
    }
    
    protected int getMaxDecsriptionLength() {
        if( maxDescriptionChars < 0 && getWidth() > 0 ) {
            if( getWidth() <= 0 ) {
                SwingUtilities.invokeLater( new Runnable() {
                    @Override
                    public void run() {
                        getMaxDecsriptionLength();
                    }
                });
                return 200;
            }
            try {
                Graphics2D g = (Graphics2D)getGraphics();
                FontMetrics fm = g.getFontMetrics( RSS_DESCRIPTION_FONT );
                double charWidth = fm.getStringBounds( "Ab c", g ).getWidth() / 4;
                double feedWidth = getWidth() - 30;
                maxDescriptionChars = (int)(1.8 * feedWidth / charWidth);
            } catch( Throwable e ) {
                maxDescriptionChars = 200;
            }
        }
        return maxDescriptionChars;
    }

    protected Component getContentHeader() {
        return null;
    }

    private JComponent buildProxyPanel() {
        Component header = getContentHeader();
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque( false );

        int row = 0;
        if( null != header ) {
            panel.add( header,  new GridBagConstraints(0,row++,1,1,1.0,0.0,
                    GridBagConstraints.CENTER,GridBagConstraints.BOTH,new Insets(0,0,0,0),0,0 ) );
        }

        panel.add( new JLabel("ErrCannotConnect"),  // NOI18N
                new GridBagConstraints(0,row++,1,1,0.0,0.0,
                GridBagConstraints.CENTER,GridBagConstraints.NONE,new Insets(5,10,10,5),0,0 ) );
        if( showProxyButton ) {
            JButton button = new JButton();
            Mnemonics.setLocalizedText( button, "ProxyConfig" );  // NOI18N
            button.setOpaque( false );
            button.addActionListener( new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    HttpProxySettings.getDefault().showConfigurationDialog();
                }
            });
            panel.add( button, new GridBagConstraints(0,row++,1,1,0.0,0.0,
                    GridBagConstraints.CENTER,GridBagConstraints.NONE,new Insets(5,10,10,5),0,0 ) );
        }
        return panel;
    }

    private JComponent buildContentLoadingLabel() {
        JLabel label = new JLabel( "ContentLoading" ); // NOI18N
        label.setHorizontalAlignment( JLabel.CENTER );
        label.setVerticalAlignment( JLabel.CENTER );
        label.setOpaque( false );
        Component header = getContentHeader();
        if( null != header ) {
            JPanel panel = new JPanel( new GridBagLayout() );
            panel.setOpaque( false );
            panel.add( header, new GridBagConstraints(0,0,1,1,1.0,1.0,
                GridBagConstraints.CENTER,GridBagConstraints.BOTH,new Insets(0,0,0,0),0,0 ) );
            panel.add( label, new GridBagConstraints(0,1,1,1,1.0,1.0,
                GridBagConstraints.CENTER,GridBagConstraints.BOTH,new Insets(0,0,0,0),0,0 ) );
            panel.setBorder( BorderFactory.createEmptyBorder(40, 0, 40, 0));
            return panel;
        }
        label.setBorder( BorderFactory.createEmptyBorder(40, 0, 40, 0));
        return label;
    }

    private JComponent buildErrorLabel() {
        Component header = getContentHeader();
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque( false );

        int row = 0;
        if( null != header ) {
            panel.add( header,  new GridBagConstraints(0,row++,1,1,1.0,0.0,
                    GridBagConstraints.CENTER,GridBagConstraints.BOTH,new Insets(0,0,0,0),0,0 ) );
        }

        panel.add( new JLabel("ErrLoadingFeed"),  // NOI18N
                new GridBagConstraints(0,row++,1,1,0.0,0.0,
                GridBagConstraints.CENTER,GridBagConstraints.NONE,new Insets(5,10,10,5),0,0 ) );
        JButton button = new JButton();
        Mnemonics.setLocalizedText( button, "Reload" );  // NOI18N
        button.setOpaque( false );
        button.addActionListener( new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                lastReload = 0;
                reload();
            }
        });
        panel.add( button, new GridBagConstraints(0,row++,1,1,0.0,0.0,
                GridBagConstraints.CENTER,GridBagConstraints.NONE,new Insets(5,10,10,5),0,0 ) );
        return panel;
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if( HttpProxySettings.PROXY_SETTINGS.equals( evt.getPropertyName() ) ) {
            removeAll();
            add( buildContentLoadingLabel(), BorderLayout.CENTER );
            lastReload = 0;
            reload();
        }
    }
    
    static class FeedHandler implements ContentHandler {
        private FeedItem currentItem;
        private StringBuffer textBuffer;
        private int maxItemCount;
        private ArrayList<FeedItem> itemList;
        
        public FeedHandler( int maxItemCount ) {
            this.maxItemCount = maxItemCount;
            itemList = new ArrayList<FeedItem>( maxItemCount );
        }

        @Override
        public void setDocumentLocator(Locator locator) {
        }

        @Override
        public void startDocument() throws SAXException {
        }

        @Override
        public void endDocument() throws SAXException {
        }

        @Override
        public void startPrefixMapping(String prefix, String uri) throws SAXException {
        }

        @Override
        public void endPrefixMapping(String prefix) throws SAXException {
        }

        @Override
        public void startElement(String uri, String localName, String qName, Attributes atts) throws SAXException {
            if( itemList.size() < maxItemCount ) {
                if( "item".equals( localName )
                        || "entry".equals( localName ) ) { // NOI18N
                    currentItem = new FeedItem();
                } else if( "link".equals( localName ) // NOI18N
                        || "pubDate".equals( localName ) // NOI18N
                        || "date".equals( localName ) // NOI18N
                        || "published".equals( localName ) // NOI18N
                        || "updated".equals( localName ) // NOI18N
                        || "description".equals( localName ) // NOI18N
                        || "content".equals( localName ) // NOI18N
                        || "title".equals( localName ) ) { // NOI18N
                    textBuffer = new StringBuffer( 110 );

                    if( "link".equals(localName) && null != currentItem && null != atts.getValue("href") )
                        currentItem.link = fixFeedItemUrl(atts.getValue("href"));
                } else if( "enclosure".equals( localName ) && null != currentItem ) { //NOI18N
                    currentItem.enclosureUrl = atts.getValue( "url" ); //NOI18N
                }
            }
        }

        @Override
        public void endElement(String uri, String localName, String qName) throws SAXException {
            if( itemList.size() < maxItemCount ) {
                if( "item".equals( localName )
                        || "entry".equals( localName ) ) { // NOI18N
                    if( null != currentItem && currentItem.isValid() ) {
                        itemList.add( currentItem );
                    }
                    currentItem = null;
                } else if( null != currentItem && null != textBuffer ) {
                    String text = textBuffer.toString().trim();
                    textBuffer = null;
                    if( 0 == text.length() )
                        text = null;

                    if( "link".equals( localName ) && null == currentItem.link ) { // NOI18N
                        currentItem.link = fixFeedItemUrl(text);
                    } else if( "pubDate".equals( localName ) // NOI18N
                            || "published".equals( localName )
                            || "date".equals( localName )
                            || "updated".equals( localName ) ) { // NOI18N
                        currentItem.dateTime = text;
                    } else if( "title".equals( localName ) ) { // NOI18N
                        currentItem.title = text;
                    } else if( "description".equals( localName )
                            || "content".equals(localName) ) { // NOI18N
                        currentItem.description = text;
                    }
                }
            }
        }

        @Override
        public void characters(char[] ch, int start, int length) throws SAXException {
            if( null != textBuffer )
                textBuffer.append( ch, start, length );
        }

        @Override
        public void ignorableWhitespace(char[] ch, int start, int length) throws SAXException {
        }

        @Override
        public void processingInstruction(String target, String data) throws SAXException {
        }

        @Override
        public void skippedEntity(String name) throws SAXException {
        }

        public ArrayList<FeedItem> getItemList() {
            return itemList;
        }

        protected String fixFeedItemUrl(String url) {
            if( null != url && (url.contains(".netbeans.org") || url.contains("/netbeans.org")) ) {//NOI18N
                if( url.contains("?") ) {
                    url = url + "&";
                } else {
                    url = url + "?";
                }
                url += "utm_source=netbeans&utm_campaign=welcomepage";
            }
            return url;
        }
    }

    protected static class FeedItem {
        public String title;
        public String link;
        public String description;
        public String dateTime;
        public String enclosureUrl;

        public boolean isValid() {
            // Von den Releases auf GitHub nur die Versionen, nicht Nightly und Update-Pakete
            return null != title && null != link
                    && (!link.contains("/releases/tag/") || link.contains("/releases/tag/v"));
        }
    }
}
