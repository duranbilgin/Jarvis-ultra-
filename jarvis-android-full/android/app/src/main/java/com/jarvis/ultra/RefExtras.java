package com.jarvis.ultra;

/** Hit regions for the overlay, palette, navigation and status reference artwork. */
final class RefExtras {
    private RefExtras() {}
    static void bind(ReferenceUI.Page p,int page){
        switch(page){
            case 15: overlay(p); break;
            case 16: palette(p); break;
            case 17: navigation(p); break;
            case 18: states(p); break;
            default: break;
        }
    }

    private static void overlay(ReferenceUI.Page p){
        // The two device pictures are illustrations, not interactive OS surfaces.
        p.tap("Yüzen küreyi yönet",344,944,653,984,"native:overlay");
    }

    private static void palette(ReferenceUI.Page p){
        final String[] colors={"02070D","071827","00D9FF","007BFF","A855F7",
                              "00FFAA","FFAA00","FF334F","E6F7FF"};
        final String[] names={"Ana arka plan","Kontrol paneli","Holografik renk","Enerji mavisi","Analiz",
                              "Başarılı işlem","Sistem uyarısı","Hata","Ana metin"};
        final int[] left={26,354,680},right={329,656,975};
        final int[] top={207,402,585},bottom={390,573,757};
        for(int i=0;i<colors.length;i++){
            final int row=i/3, column=i%3;
            p.tap(names[i]+" vurgusunu seç",left[column],top[row],right[column],bottom[row],
                  "native:accent:"+colors[i]);
        }
        p.tap("Arayüz durum örneklerini aç",645,839,910,907,"page:18");
    }

    private static void navigation(ReferenceUI.Page p){
        final String[] names={"Ana Ekran","Sohbet","JARVIS","Kontrol","Menü"};
        final String[] targets={"page:2","page:4","page:3","page:5","native:menu"};
        final int[][] bands={{338,470},{599,719},{827,945}};
        final int[][] centers={{129,307,499,697,872},{143,324,499,687,865},{137,310,499,684,862}};
        final int[] left={17,20,20},right={980,966,968};
        final int[] coreTop={268,551,779};
        for(int row=0;row<bands.length;row++){
            for(int i=0;i<names.length;i++){
                int x1=i==0?left[row]:(centers[row][i-1]+centers[row][i])/2;
                int x2=i==names.length-1?right[row]:(centers[row][i]+centers[row][i+1])/2;
                p.tap(names[i],x1,i==2?coreTop[row]:bands[row][0],x2,bands[row][1],targets[i]);
            }
        }
    }

    private static void states(ReferenceUI.Page p){
        p.tap("Bağlantıyı tekrar kontrol et",592,433,935,477,"native:retry:network");
        p.tap("İzinleri aç",603,550,944,600,"page:12");
        p.tap("Ana ekrana dön ve tekrar dene",562,674,935,724,"page:2");
        p.tap("Hareketi azalt",788,765,957,835,"native:motion");
    }
}
