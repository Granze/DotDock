package it.granze.duetto;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Check both Android translations, their arguments and the saved clock-style indices. */
public final class TranslationTest {
    private static Map<String,String> strings(String qualifier) throws Exception {
        File file=new File("app/src/main/res/values"+qualifier+"/strings.xml");
        Document doc=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
        Map<String,String> strings=new HashMap<>();
        NodeList list=doc.getElementsByTagName("string");
        for(int i=0;i<list.getLength();i++){
            Element item=(Element)list.item(i);
            String key=item.getAttribute("name"),value=item.getTextContent();
            if(value.trim().isEmpty() || strings.put(key,value)!=null)throw new AssertionError(key);
        }
        Element styles=(Element)doc.getElementsByTagName("string-array").item(0);
        NodeList labels=styles.getElementsByTagName("item");
        if(!"clock_styles".equals(styles.getAttribute("name")) || labels.getLength()!=4 ||
                !"Flip Clock".equals(labels.item(ClockLayout.FLIP).getTextContent()) ||
                !"Fuzzy Clock".equals(labels.item(ClockLayout.FUZZY).getTextContent()))
            throw new AssertionError("clock styles");
        return strings;
    }
    private static List<String> arguments(String value) {
        List<String> tokens=new ArrayList<>();
        Matcher matcher=Pattern.compile("%(?:[0-9]+[$])?[ds%]").matcher(value);
        while(matcher.find())tokens.add(matcher.group());
        Collections.sort(tokens);
        return tokens;
    }
    public static void main(String[] args) throws Exception {
        Map<String,String> en=strings(""),it=strings("-it");
        if(!en.keySet().equals(it.keySet()) || !"en".equals(en.get("language_code")) ||
                !"it".equals(it.get("language_code")))throw new AssertionError("language resources");
        for(String key:en.keySet())
            if(!arguments(en.get(key)).equals(arguments(it.get(key))))throw new AssertionError(key);
        for(Map<String,String> lang:java.util.Arrays.asList(en,it)){
            String wake=String.format(Locale.ROOT,lang.get("wake_phrase"),"Huginn");
            if(!wake.equals("Hei Huginn") || lang.containsKey("name_only") ||
               !String.format(Locale.ROOT,lang.get("teach_phrase"),wake).contains(wake) ||
               !String.format(Locale.ROOT,lang.get("wake_ready"),wake).contains(wake))
                throw new AssertionError("single wake phrase");
            for(int i=1;i<=3;i++)for(String key:new String[]{"repeat_phrase","probe_speak"})
                if(!String.format(Locale.ROOT,lang.get(key),i,3,wake).contains(wake))
                    throw new AssertionError(key);
            if(!String.format(Locale.ROOT,lang.get("brightness_value"),25).endsWith("25%") ||
               !String.format(Locale.ROOT,lang.get("link_confirmation"),12L,"Nora").contains("Nora"))
                throw new AssertionError("formatted text");
        }
        System.out.println("OK: "+en.size()+" English and Italian strings, format arguments and four clock styles");
    }
}
