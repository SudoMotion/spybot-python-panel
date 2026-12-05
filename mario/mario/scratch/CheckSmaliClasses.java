public class CheckSmaliClasses {
    public static void main(String[] args) {
        String[] classesToCheck = {
            "com.android.tools.smali.smali.Smali",
            "com.android.tools.smali.smali.SmaliOptions",
            "com.android.tools.smali.baksmali.Baksmali",
            "com.android.tools.smali.dexlib2.DexFileFactory",
            "com.android.tools.smali.dexlib2.writer.pool.DexPool"
        };
        for (String c : classesToCheck) {
            try {
                Class.forName(c);
                System.out.println("FOUND: " + c);
            } catch (ClassNotFoundException e) {
                System.out.println("NOT FOUND: " + c);
            }
        }
    }
}
