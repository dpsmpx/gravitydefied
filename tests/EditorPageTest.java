import org.happysanta.gd.Menu.EditorPage;

public final class EditorPageTest {
    private static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        for(int total:new int[]{0,1,31,32,33,63,64,65,100,16384,65536}){
            int next=0,pages=new EditorPage(total,0).pages;
            for(int i=0;i<pages;i++){
                EditorPage p=new EditorPage(total,i);
                check(p.index==i&&p.start==next&&p.end-p.start<=EditorPage.SIZE&&p.end<=total);
                for(int j=p.start;j<p.end;j++)check(EditorPage.forItem(j)==i);
                next=p.end;
            }
            check(next==total);
            check(new EditorPage(total,-4).index==0);
            check(new EditorPage(total,Integer.MAX_VALUE).index==pages-1);
        }
        EditorPage max=new EditorPage(Integer.MAX_VALUE,Integer.MAX_VALUE);
        check(max.end==Integer.MAX_VALUE&&max.end>max.start);
        int[] groups={31,2,64,3};
        int total=100;
        int seen=0;
        for(int index=0;index<new EditorPage(total,0).pages;index++){
            EditorPage page=new EditorPage(total,index);
            int offset=0;
            for(int size:groups){
                int first=Math.max(0,page.start-offset),last=Math.min(size,page.end-offset);
                for(int i=first;i<last;i++){
                    check(offset+i==seen++);
                }
                offset+=size;
            }
        }
        check(seen==total);
        try{new EditorPage(-1,0);throw new AssertionError();}catch(IllegalArgumentException expected){}
        try{EditorPage.forItem(-1);throw new AssertionError();}catch(IllegalArgumentException expected){}
        System.out.println("EditorPageTest PASS");
    }
}
