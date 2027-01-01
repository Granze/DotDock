package it.granze.duetto;

import java.util.Locale;
import java.text.Normalizer;

final class Choice {
    enum Status { READY, MISSING, NEED_PROFILE, NEED_BIND, REPLACED, PAUSED, LOCKED, AMBIGUOUS, UNAVAILABLE }
    // A previous binding opts existing users in unless they explicitly chose one profile.
    static int count(boolean hasBinding, Boolean multiple) {
        return (multiple != null ? multiple : hasBinding) ? 2 : 1;
    }
    static boolean enabled(int slot, int count) {
        return slot == 0 || (slot == 1 && count == 2);
    }
    static String dotName(CharSequence offered){
        if(offered==null)return null;
        String s=offered.toString().trim();
        if(s.isEmpty() || s.length()>60 || key(s).isEmpty() ||
           "ChatGPT".equalsIgnoreCase(s) || "Dot".equalsIgnoreCase(s) ||
           "Dots".equalsIgnoreCase(s) || "Chiama".equalsIgnoreCase(s) ||
           "Call".equalsIgnoreCase(s) || s.contains("://") || s.contains("@"))return null;
        for(int i=0;i<s.length();i++)if(Character.isISOControl(s.charAt(i)))return null;
        return s;
    }
    static boolean sameAvatar(long serial,String name,long savedSerial,String savedName){
        return serial>=0 && serial==savedSerial && dotName(name)!=null && name.equals(savedName);
    }
    static boolean setupComplete(long current,long confirmed){
        return current>=0 && current==confirmed;
    }
    static String callerName(String label,CharSequence fromNotification){
        String current=dotName(fromNotification);
        return current==null?label:current;
    }
    static Status binding(long serial, long saved, int number) {
        if (number == 0) return saved < 0 ? Status.NEED_PROFILE : Status.REPLACED;
        if (number != 1) return Status.AMBIGUOUS;
        if (serial < 0) return Status.UNAVAILABLE;
        if (saved < 0) return Status.NEED_BIND;
        return saved == serial ? Status.READY : Status.REPLACED;
    }
    private static String key(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "").replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }
}
