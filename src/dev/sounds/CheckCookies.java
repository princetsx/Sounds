package dev.sounds;
import org.apache.http.*;
import org.apache.http.protocol.*;
import org.apache.http.message.*;
import java.nio.file.*;
class CheckCookies {
 public static void main(String[] args)throws Throwable{
 var p=Path.of("fake.txt");Files.writeString(p,".youtube.com\tTRUE\t/\tTRUE\t0\tTest\tdummy\n.youtube.com\tTRUE\t/\tTRUE\t100\tOld\texpired\n");
 var c=new YoutubeCookies(p);
 for(String host:new String[]{"www.youtube.com","youtube.com.example.org","example.org"}){
 var ctx=new BasicHttpContext();ctx.setAttribute(HttpCoreContext.HTTP_TARGET_HOST,new HttpHost(host,443,"https"));
 var r=new BasicHttpRequest("POST","/youtubei/v1/player?prettyPrint=false");
 c.process(r,ctx);
 if(host.equals("www.youtube.com")?!r.getFirstHeader("Cookie").getValue().equals("Test=dummy"):r.containsHeader("Cookie"))throw new AssertionError();
 }
 CheckEngine.test();
 System.out.println("scope + expiry passed");
 }}
