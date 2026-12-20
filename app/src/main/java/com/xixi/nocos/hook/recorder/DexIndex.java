package com.xixi.nocos.hook.recorder;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** Inspects actual DEX instructions and signatures without depending on obfuscated names. */
final class DexIndex implements AutoCloseable {
    final List<Unit> units = new ArrayList<>();
    final Map<String, Code> definitions = new HashMap<>();
    static final int STATIC = 8;
    static String key(Member m) { return m.owner + "->" + m.name + m.type; }
    static class Member {
        final String owner, name, type;
        Member(String o, String n, String t) { owner=o; name=n; type=t; }
        @Override public String toString() { return key(this); }
    }
    static final class Event {
        final String text;
        final Member member;
        final int opcode;
        int register=-1;
        int[] arguments;
        Event(String s, Member m, int op) { text=s; member=m; opcode=op; }
        boolean read() { return opcode>=0x52 && opcode<=0x58 || opcode>=0x60 && opcode<=0x66; }
        boolean write() { return opcode>=0x59 && opcode<=0x5f || opcode>=0x67 && opcode<=0x6d; }
        boolean invoke() { return opcode>=0x6e && opcode<=0x72 || opcode>=0x74 && opcode<=0x78; }
    }
    static final class Code extends Member {
        final Unit unit;
        final int offset, access;
        private List<Event> events;
        Code(Unit u, Member m, int off, int flags) { super(m.owner,m.name,m.type);unit=u;offset=off;access=flags; }
        List<Event> events() {
            if(events==null) events=unit.events(offset);
            return events;
        }
        boolean has(String text) {
            for(Event e:events()) if(e.text!=null && e.text.contains(text)) return true;
            return false;
        }
        boolean calls(String owner,String name) {
            for(Event e:events()) if(e.invoke() && e.member.owner.equals(owner) && e.member.name.equals(name)) return true;
            return false;
        }
        boolean reads(String field) {
            for(Event e:events()) if(e.read() && e.member.name.equals(field)) return true;
            return false;
        }
    }
    static DexIndex open(String... paths) throws IOException {
        DexIndex index=new DexIndex();
        try {
            for(String path:paths) {
                try(ZipFile apk=new ZipFile(path)) {
                    Enumeration<? extends ZipEntry> entries=apk.entries();
                    while(entries.hasMoreElements()) {
                        ZipEntry e=entries.nextElement();
                        if(!e.getName().matches("classes([2-9][0-9]*|1[0-9]+)?\\.dex")) continue;
                        if(e.getSize()<112 || e.getSize()>96L*1024*1024) throw new IOException("DEX size");
                        byte[] bytes;
                        try(InputStream in=apk.getInputStream(e);ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                            byte[] buffer=new byte[16384];int n;
                            while((n=in.read(buffer))!=-1) {
                                if(out.size()+n>96*1024*1024) throw new IOException("DEX limit");
                                out.write(buffer,0,n);
                            }
                            bytes=out.toByteArray();
                        }
                        Unit u=new Unit(bytes);
                        index.units.add(u);
                        for(Code c:u.codes) {
                            if(index.definitions.put(key(c),c)!=null) throw new IOException("Duplicate DEX method");
                        }
                    }
                }
            }
            if(index.units.isEmpty()) throw new IOException("No DEX");
            return index;
        } catch(RuntimeException e) { index.close();throw new IOException("Invalid DEX",e); }
          catch(IOException e) { index.close();throw e; }
    }
    List<Code> all() { return new ArrayList<>(definitions.values()); }
    List<Code> owner(String type) {
        List<Code> out=new ArrayList<>();
        for(Code c:definitions.values()) if(c.owner.equals(type)) out.add(c);
        return out;
    }
    Code definition(Member ref) { return definitions.get(key(ref)); }
    @Override public void close() { definitions.clear();units.clear(); }

    static final class Unit {
        final byte[] b;
        final String[] strings,types;
        final int[] protos;
        final Member[] fields,methods;
        final List<Code> codes=new ArrayList<>();
        int p;
        int u16(int pos) { return (b[pos]&255)|((b[pos+1]&255)<<8); }
        int i32(int pos) { return u16(pos)|(u16(pos+2)<<16); }
        int count(int pos,int stride) {
            int n=i32(pos),off=i32(pos+4);
            if(n<0 || off<0 || (long)off+(long)n*stride>b.length) throw new IllegalArgumentException("DEX table");
            return n;
        }
        int leb() {
            int result=0;
            for(int shift=0;shift<35;shift+=7) {
                int v=b[p++]&255;
                if(shift==28 && (v&0xf0)!=0) throw new IllegalArgumentException("ULEB128");
                result|=(v&127)<<shift;
                if(v<128) return result;
            }
            throw new IllegalArgumentException("ULEB128");
        }
        String stringAt(int off) {
            p=off;leb();int start=p;
            while(b[p]!=0) p++;
            return new String(b,start,p-start,StandardCharsets.UTF_8);
        }
        Unit(byte[] bytes) {
            b=bytes;
            if(b.length<112 || b[0]!='d' || b[1]!='e' || b[2]!='x' || b[3]!='\n' ||
                    i32(32)!=b.length || i32(36)!=112 || i32(40)!=0x12345678)
                throw new IllegalArgumentException("DEX header");
            strings=new String[count(56,4)];
            for(int i=0;i<strings.length;i++) strings[i]=stringAt(i32(i32(60)+4*i));
            types=new String[count(64,4)];
            for(int i=0;i<types.length;i++) types[i]=strings[i32(i32(68)+4*i)];
            protos=new int[count(72,12)];
            for(int i=0;i<protos.length;i++) protos[i]=i32(76)+12*i;
            fields=new Member[count(80,8)];
            for(int i=0;i<fields.length;i++) {
                int off=i32(84)+8*i;
                fields[i]=new Member(types[u16(off)],strings[i32(off+4)],types[u16(off+2)]);
            }
            methods=new Member[count(88,8)];
            for(int i=0;i<methods.length;i++) {
                int off=i32(92)+8*i,proto=protos[u16(off+2)],list=i32(proto+8);
                StringBuilder desc=new StringBuilder("(");
                if(list!=0) {
                    int n=i32(list);
                    if(n<0 || (long)list+4L+2L*n>b.length) throw new IllegalArgumentException("Parameters");
                    for(int j=0;j<n;j++) desc.append(types[u16(list+4+2*j)]);
                }
                desc.append(')').append(types[i32(proto+4)]);
                methods[i]=new Member(types[u16(off)],strings[i32(off+4)],desc.toString());
            }
            int classes=count(96,32);
            for(int i=0;i<classes;i++) {
                p=i32(i32(100)+32*i+24);
                if(p==0) continue;
                int stat=leb(),instance=leb(),direct=leb(),virtual=leb();
                for(int j=0;j<stat+instance;j++) { leb();leb(); }
                readMethods(direct);readMethods(virtual);
            }
        }
        void readMethods(int n) {
            if(n<0 || n>methods.length) throw new IllegalArgumentException("Method count");
            int id=0;
            for(int i=0;i<n;i++) {
                id+=leb();int flags=leb(),off=leb();
                if(off!=0) codes.add(new Code(this,methods[id],off,flags));
            }
        }
        List<Event> events(int off) {
            int n=i32(off+12),start=off+16;
            if(n<0 || (long)start+2L*n>b.length) throw new IllegalArgumentException("Code size");
            List<Event> out=new ArrayList<>();
            for(int pc=0;pc<n;) {
                int at=start+2*pc,word=u16(at),op=word&255,width=width(op);
                if(op==0 && word!=0) {
                    if(word==0x100) width=4+2*u16(at+2);
                    else if(word==0x200) width=2+4*u16(at+2);
                    else if(word==0x300) {
                        long size=Integer.toUnsignedLong(i32(at+4))*u16(at+2);
                        if(size>Integer.MAX_VALUE) throw new IllegalArgumentException("Array payload");
                        width=4+(int)((size+1)/2);
                    } else throw new IllegalArgumentException("Payload opcode");
                }
                if(width<=0 || (long)pc+width>n) throw new IllegalArgumentException("Instruction width");
                Event event=null;
                if(op==0x1a || op==0x1b) {
                    event=new Event(strings[op==0x1a?u16(at+2):i32(at+2)],null,op);
                    event.register=word>>>8;
                } else if(op>=0x52 && op<=0x6d) {
                    event=new Event(null,fields[u16(at+2)],op);
                    event.register=op<=0x5f?(word>>>8)&15:word>>>8;
                } else if(op>=0x6e && op<=0x72 || op>=0x74 && op<=0x78 || op==0xfa || op==0xfb) {
                    event=new Event(null,methods[u16(at+2)],op);
                    boolean range=op>=0x74 && op<=0x78 || op==0xfb;
                    int count=range?word>>>8:word>>>12, packed=u16(at+4);
                    event.arguments=new int[count];
                    for(int i=0;i<count;i++) event.arguments[i]=range?packed+i:i<4?(packed>>>(4*i))&15:(word>>>8)&15;
                }
                if(event!=null) out.add(event);
                pc+=width;
            }
            return out;
        }
        static int width(int op) {
            if(op==0x18) return 5;
            if(op==0xfa || op==0xfb) return 4;
            if(op==0x03 || op==0x06 || op==0x09 || op==0x14 || op==0x17 || op==0x1b ||
                    op>=0x24 && op<=0x26 || op>=0x2a && op<=0x2c ||
                    op>=0x6e && op<=0x72 || op>=0x74 && op<=0x78 || op==0xfc || op==0xfd) return 3;
            if(op==0x02 || op==0x05 || op==0x08 || op==0x13 || op==0x15 || op==0x16 ||
                    op==0x19 || op==0x1a || op==0x1c || op==0x1f || op==0x20 || op==0x22 ||
                    op==0x23 || op==0x29 || op>=0x2d && op<=0x3d ||
                    op>=0x44 && op<=0x6d || op>=0x90 && op<=0xaf ||
                    op>=0xd0 && op<=0xe2 || op==0xfe || op==0xff) return 2;
            if(op<=0x12 || op==0x1d || op==0x1e || op==0x21 || op==0x27 || op==0x28 ||
                    op>=0x7b && op<=0x8f || op>=0xb0 && op<=0xcf) return 1;
            throw new IllegalArgumentException("Unsupported DEX opcode " + op);
        }
    }
}
