package dev.sounds;
import java.nio.file.*;
import java.util.*;
import java.net.URI;
import org.apache.http.*;
import org.apache.http.protocol.*;
import dev.lavalink.youtube.YoutubeAudioSourceManager;

final class YoutubeCookies implements HttpRequestInterceptor {
    private record Entry(String pair, long expires) {}
    private final List<Entry> entries=new ArrayList<>();
    private static final Set<YoutubeAudioSourceManager> installed=Collections.newSetFromMap(new WeakHashMap<>());
    static synchronized void install(YoutubeAudioSourceManager manager){
        String file=System.getenv("SOUNDS_YOUTUBE_COOKIE_FILE");
        if(file==null||file.isBlank()||installed.contains(manager))return;
        try{
            var handler=new YoutubeCookies(Path.of(file));
            if(handler.header().isEmpty())throw new IllegalArgumentException();
            manager.getHttpInterfaceManager().configureBuilder(b -> b.addInterceptorLast(handler));
            installed.add(manager);
            Mirror.log.info("Sounds YouTube private cookie file loaded");
        }catch(Exception e){Mirror.log.warn("Sounds YouTube cookie file unavailable or invalid. Continuing without cookies.");}
    }
    YoutubeCookies(Path path)throws Exception{
        if(!Files.isRegularFile(path)||Files.size(path)>131072)throw new IllegalArgumentException();
        for(String line:Files.readAllLines(path)){
            String[] f=line.replaceFirst("^#HttpOnly_","").split("\t",-1);
            if(f.length!=7||!(f[0].equals("www.youtube.com")||f[0].equals(".youtube.com")&&f[1].equals("TRUE"))||
               !f[2].equals("/")||!f[5].matches("[A-Za-z0-9_.-]+")||!f[6].matches("[!-~]+")||f[6].contains(";"))continue;
            try{entries.add(new Entry(f[5]+"="+f[6],Long.parseLong(f[4])));}catch(NumberFormatException ignored){}
        }
    }
    String header(){
        long now=System.currentTimeMillis()/1000;
        var v=new StringJoiner("; ");
        for(var e:entries)if(e.expires==0||e.expires>now)v.add(e.pair);
        return v.toString();
    }
    public void process(HttpRequest r,HttpContext ctx){
        HttpHost h=(HttpHost)ctx.getAttribute(HttpCoreContext.HTTP_TARGET_HOST);
        if(h==null||!"https".equals(h.getSchemeName())||!"www.youtube.com".equalsIgnoreCase(h.getHostName())||
           (h.getPort()!=443&&h.getPort()!=-1)||!"POST".equals(r.getRequestLine().getMethod())||r.containsHeader("Authorization"))return;
        URI u=URI.create(r.getRequestLine().getUri());
        if(u.getRawAuthority()!=null||u.isAbsolute()||!"/youtubei/v1/player".equals(u.getRawPath()))return;
        String value=header();
        if(!value.isEmpty())r.setHeader("Cookie",value);
    }
}
