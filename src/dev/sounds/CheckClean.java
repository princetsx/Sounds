package dev.sounds;
public class CheckClean{
 public static void main(String[] args)throws Exception{
  Master f=new Master("clean",2,new CheckMaster.Sink(),new double[20],new Master.Metrics());
  float[][] buf=new float[2][48000];
  for(int i=0;i<48000;i++)buf[0][i]=(float)(.2*Math.sin(i*.2));
  var input=buf[0].clone();
  for(int i=0;i<48000;i+=960)f.process(buf,i,960);
  for(int i=10;i<48000;i++)if(input[i-10]!=buf[0][i]||buf[1][i]!=0)throw new AssertionError();
  f.seekPerformed(0,0);
  float[][] hit=new float[2][32];hit[0][0]=2;hit[1][0]=1;
  f.process(hit,0,32);
  if(hit[0][10]>.86001||hit[0][10]<.85||hit[0][10]!=2*hit[1][10])throw new AssertionError();
  System.out.println("clean PCM exact below ceiling, stereo linked peak OK");
 }
}
