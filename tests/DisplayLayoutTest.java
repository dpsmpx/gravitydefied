import org.happysanta.gd.DisplayLayout;
public final class DisplayLayoutTest{
 static void yes(boolean v){if(!v)throw new AssertionError();}
 public static void main(String[] args){
  for(int mode=0;mode<5;mode++)yes(DisplayLayout.orientation(mode)==mode);
  yes(DisplayLayout.orientation(-1)==0&&DisplayLayout.orientation(5)==0);
  for(boolean menu:new boolean[]{false,true})for(boolean keyboard:new boolean[]{false,true})for(boolean name:new boolean[]{false,true}){
   yes(!DisplayLayout.keyboardVisible(true,menu,keyboard,name));
   yes(DisplayLayout.keyboardVisible(false,menu,keyboard,name)==(!menu||keyboard||name));
  }
  for(int height:new int[]{1080,2400,480,320,192,60}){
   int row=DisplayLayout.rowHeight(150,height,30);
   int reserve=DisplayLayout.keyboardReserve(height,row,30,20);
   yes(row>=1&&reserve<=Math.round(height*.45f));
   int compact=DisplayLayout.gameHeight(height,reserve,false,true,false);
   yes(compact==height-reserve&&compact>0);
   yes(DisplayLayout.gameHeight(height,reserve,false,true,true)==height);
   yes(DisplayLayout.gameHeight(height,reserve,true,true,false)==height);
   yes(DisplayLayout.gameHeight(height,reserve,false,false,false)==height);
   yes(DisplayLayout.cameraOffset(reserve,false,false,false)==0);
   yes(DisplayLayout.cameraOffset(reserve,true,true,false)==0);
   yes(DisplayLayout.cameraOffset(reserve,true,false,true)==0);
   yes(DisplayLayout.cameraOffset(reserve,true,false,false)==reserve/2);
  }
  yes(DisplayLayout.gameHeight(0,100,false,true,false)==0);
  System.out.println("DisplayLayoutTest PASS");
 }
}
