package com.xixi.nocos.hook.recorder;
public final class ProfileCheck {
    public static void main(String[] paths) throws Exception {
        boolean rejected=paths[0].equals("--reject");
        if(rejected) paths=java.util.Arrays.copyOfRange(paths,1,paths.length);
        long start=System.nanoTime();
        try(DexIndex dex=DexIndex.open(paths)) {
            RecorderProfile p;
            try {p=new RecorderProfile(dex);}
            catch(IllegalStateException expected) {
                if(!rejected) throw expected;
                System.out.println("Incompatible interface rejected " + expected.getMessage());return;
            }
            if(rejected) throw new AssertionError("Changed/ambiguous host accepted");
            p.roles.forEach((role,ref)->System.out.println(role+" = "+ref));
            System.out.println("Scanned " + dex.definitions.size() + " methods in " + ((System.nanoTime()-start)/1000000) + " ms");
        }
    }
}
