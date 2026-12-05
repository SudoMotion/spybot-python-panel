import java.io.File;
import java.util.jar.JarFile;
import java.util.Enumeration;
import java.util.zip.ZipEntry;

public class FindSmaliAssembler {
    public static void main(String[] args) {
        String[] searchPaths = {
            "/Applications/Android Studio.app",
            "/Users/spider/.gradle"
        };
        for (String p : searchPaths) {
            scanDir(new File(p));
        }
    }
    static void scanDir(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] subs = f.listFiles();
            if (subs != null) for (File s : subs) scanDir(s);
        } else if (f.getName().endsWith(".jar")) {
            try (JarFile jf = new JarFile(f)) {
                Enumeration<? extends ZipEntry> en = jf.entries();
                while (en.hasMoreElements()) {
                    ZipEntry ze = en.nextElement();
                    if (ze.getName().contains("smali/Smali.class") || ze.getName().contains("smali/smali/Smali.class")) {
                        System.out.println("FOUND SMALI ASSEMBLER IN: " + f.getAbsolutePath() + " -> " + ze.getName());
                    }
                }
            } catch (Throwable ignored) {}
        }
    }
}
