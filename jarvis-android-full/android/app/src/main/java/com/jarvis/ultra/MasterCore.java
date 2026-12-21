package com.jarvis.ultra;

/** Session-only coordinator for approved command plans; no prompts or contacts retained. */
final class MasterCore {
    private long revision;
    private String status="Beklemede";
    private int completed, interrupted, failed;
    private boolean localOnly;

    long offer() {
        status="Onay bekliyor";
        return ++revision;
    }

    boolean current(long ticket) { return revision==ticket; }
    boolean localOnly() { return localOnly; }
    void setLocalOnly(boolean value) {
        if(localOnly==value)return;
        localOnly=value;
        invalidate();
    }

    void invalidate() {
        revision++;
        if(status.equals("Onay bekliyor")){
            interrupted++;
            status="Önizleme iptal edildi";
        }
    }

    void stopped() {
        invalidate();
        status="Durdurma uygulandı";
    }

    void result(long ticket,boolean success) {
        if(!current(ticket))return;
        revision++;
        if(success){completed++;status="Plan tamamlandı";}
        else{failed++;status="Plan hata nedeniyle kesildi";}
    }

    String summary() {
        return status+"\nTamamlanan: "+completed+"  •  Kesilen: "+failed+"  •  İptal: "+interrupted;
    }
}
