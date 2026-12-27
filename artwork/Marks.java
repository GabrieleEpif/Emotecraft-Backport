// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Vorian, for original contributions to the unofficial backport.
// Independent shapes in a 100-unit coordinate system. No external images, skins or fonts.
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import javax.imageio.ImageIO;

public final class Marks {
    static final Color ink=c(0x102039), white=c(0xf6faff), jade=c(0x36e3c1), teal=c(0x0eaaab),
        pine=c(0x05677e), gold=c(0xffc153), orange=c(0xf4843f), aqua=c(0xb9fbf3), blue=c(0x5caaff);
    static Color c(int rgb) { return new Color(rgb); }
    final BufferedImage bitmap;
    final Graphics2D g;
    Marks(int size) {
        bitmap=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
        g=bitmap.createGraphics();
        g.scale(size/100.0,size/100.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);
    }
    void save(Path path) throws IOException {
        g.dispose();
        Files.createDirectories(path.getParent());
        if (!ImageIO.write(bitmap,"PNG",path.toFile())) throw new IOException("Missing PNG writer");
    }
    void fill(Paint color,Shape shape){g.setPaint(color);g.fill(shape);}
    void box(Paint color,double x,double y,double w,double h,double radius) {
        fill(color,new RoundRectangle2D.Double(x,y,w,h,radius*2,radius*2));
    }
    void dot(Color color,double x,double y,double r){fill(color,new Ellipse2D.Double(x-r,y-r,2*r,2*r));}
    static Path2D path(double... p){
        Path2D a=new Path2D.Double();
        a.moveTo(p[0],p[1]);
        for(int i=2;i<p.length;i+=2)a.lineTo(p[i],p[i+1]);
        return a;
    }
    void poly(Paint color,double... p){Path2D s=path(p);s.closePath();fill(color,s);}
    void stroke(Color color,double w,Shape s){
        g.setPaint(color);
        g.setStroke(new BasicStroke((float)w,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(s);
    }
    void line(Color color,double w,double... p){stroke(color,w,path(p));}
    void arc(Color color,double w,double a,double b,double x,double y,double u,double v) {
        stroke(color,w,new QuadCurve2D.Double(a,b,x,y,u,v));
    }
    void glint(double x,double y,double size,Color color){
        double r=size,d=r*.30;
        poly(color,x,y-r,x+d,y-d,x+r,y,x+d,y+d,x,y+r,x-d,y+d,x-r,y,x-d,y-d);
    }
    void avatar(String module){
        Color low=switch(module){case "pal"->c(0x322c69);case "bend"->c(0x512945);default->c(0x06465d);};
        fill(new GradientPaint(5,90,ink,96,0,low),new Rectangle(100,100));
        switch(module){
            case "emotecraft" -> {
                // A talking smile with a small glint over the lifted corner.
                g.rotate(-.11,50,48);
                box(pine,13,22,70,56,17);
                poly(pine,26,66,26,90,49,74);
                box(jade,13,17,70,56,17);
                poly(jade,26,65,26,85,49,69);
                arc(aqua,3,18,33,19,21,32,21);
                line(aqua,3,33,21,52,21);
                arc(ink,5.3,27,42,32,32,37,42);
                arc(ink,5.3,56,42,61,32,66,42);
                arc(ink,5.3,34,53,46,66,60,53);
                glint(79,20,16,ink);glint(79,20,11,gold);
            }
            case "pal" -> {
                // Animation timeline. The three keyframes trace an arc.
                Color lilac=c(0xbca7ff);
                arc(lilac,5,16,58,43,9,83,56);
                dot(white,17,55,7);dot(white,83,55,7);
                poly(ink,51,13,71,33,51,53,31,33);
                poly(lilac,51,18,66,33,51,48,36,33);
                poly(white,51,18,51,48,36,33);
                box(c(0x8272ef),13,71,74,8,4);
                box(lilac,13,71,38,8,4);
                box(ink,43,59,16,30,7);box(gold,47,62,8,24,4);
            }
            case "bend" -> {
                // Two rigid volumes share a hinge.
                Color ruby=c(0xe64e54), coral=c(0xff7961), dark=c(0xad334f);
                poly(dark,14,39,36,29,60,54,49,72,33,81,14,63);
                poly(coral,14,39,35,29,60,53,39,63);
                poly(ruby,14,39,39,63,39,82,14,60);
                poly(dark,39,63,62,49,62,69,39,82);
                poly(orange,39,63,75,27,89,34,89,54,54,88,39,82);
                poly(gold,39,63,74,28,89,34,54,70);
                poly(c(0xffe6a2),39,63,54,70,54,88,39,82);
                dot(ink,47,66,10);dot(white,47,66,5);
                arc(white,4,36,17,47,12,59,18);
                poly(white,62,22,50,21,59,11);
            }
            default -> throw new IllegalArgumentException(module);
        }
    }

    // Coordinates are shoulder, elbow and wrist, or hip, knee and shoe.
    void limb(boolean arm,boolean far,double... p){
        double x=p[4],y=p[5];
        line(ink,15,p);line(arm?(far?teal:jade):(far?pine:teal),9,p);
        dot(ink,x,y,7.8);dot(arm?gold:white,x,y,4.7);
    }
    void torso(double x,double y,double a,double b){
        line(ink,28,x,y,a,b);
        line(jade,22,x,y,a,b);
        line(teal,5,x-6,y+1,a-6,b);
        line(aqua,2.4,x+5,y-3,x+5,y+1);
    }
    void head(double x,double y,double angle,int look){
        AffineTransform keep=g.getTransform();
        g.translate(x,y);g.rotate(angle);
        dot(ink,0,0,16);dot(white,0,0,12.7);
        box(aqua,-9,-3,19,11,5);
        box(ink,-10+look*2,-4,20,11,5.5);
        line(jade,2.6,-4+look*3,.5,-4+look*3,2.5);
        line(jade,2.6,4+look*3,.5,4+look*3,2.5);
        g.setTransform(keep);
    }
    void ray(double... p){line(ink,5.8,p);line(gold,3.0,p);}
    void person(int dx,int dy,int tilt){
        limb(false,true,46+dx,58+dy,39,72,36,87);
        limb(false,false,54+dx,58+dy,59,72,63,87);
        torso(50+dx,39+dy,50+dx,56+dy);
        head(50+dx,21+dy,tilt*.1,0);
    }
    void icon(String action){
        switch(action){
            case "backflip" -> {
                arc(ink,7,9,65,3,18,53,13);arc(gold,3,9,65,3,18,53,13);
                poly(ink,46,3,65,13,46,26);poly(gold,49,9,59,13,49,20);
                limb(false,true,64,38,79,22,89,35);
                limb(false,false,55,36,47,24,34,32);
                limb(true,true,67,51,86,56,86,76);
                torso(57,38,64,53);head(60,77,-2.8,-1);
                limb(true,false,51,52,32,55,27,73);
            }
            case "clap" -> {
                person(-6,1,-1);
                limb(true,true,53,40,67,53,77,34);
                limb(true,false,34,41,49,53,70,34);
                ray(68,18,66,9);ray(78,19,83,10);ray(86,25,94,22);
            }
            case "club_penguin_dance" -> {
                limb(false,true,44,56,32,73,18,74);
                limb(false,false,54,56,61,73,73,86);
                limb(true,true,33,39,19,45,11,58);
                torso(43,38,49,56);head(37,20,-.26,1);
                limb(true,false,52,37,71,41,80,22);
                ray(84,42,90,35);ray(14,32,21,28);
            }
            case "crying" -> {
                person(0,4,0);
                limb(true,true,39,42,25,44,39,27);
                limb(true,false,61,42,75,44,61,27);
                for(int x:new int[]{17,83}){
                    poly(ink,x,17,x+6,28,x-6,28);dot(ink,x,28,6.1);
                    poly(blue,x,22,x+3.6,28,x-3.6,28);dot(blue,x,28,3.8);
                }
            }
            case "here" -> {
                limb(true,true,38,43,20,34,12,16);
                limb(true,false,62,43,80,34,88,16);
                person(0,4,0);glint(50,5,5,gold);
            }
            case "kazotsky_kick" -> {
                limb(false,true,57,58,77,71,66,85);
                limb(false,false,49,58,31,66,11,55);
                torso(53,42,53,56);head(53,23,.16,-1);
                limb(true,true,64,42,72,56,44,50);
                limb(true,false,43,42,34,56,60,48);
                ray(11,39,17,44);ray(27,38,26,43);
            }
            case "palm" -> {
                person(0,5,3);
                limb(true,true,39,44,28,59,28,73);
                limb(true,false,60,44,71,51,48,22);
                ray(79,20,86,16);ray(79,28,89,31);
            }
            case "point" -> {
                limb(true,true,29,43,16,55,17,69);
                person(-10,1,1);
                limb(true,false,51,40,68,39,83,39);
                line(ink,8,83,37,93,37);line(gold,3.3,83,37,93,37);
                ray(85,26,88,19);ray(86,52,90,59);
            }
            case "roblox_potion_dance" -> {
                limb(false,true,43,55,34,71,14,84);
                limb(false,false,53,55,64,70,84,86);
                limb(true,true,35,41,22,31,10,31);
                torso(46,39,48,56);head(50,20,.17,0);
                limb(true,false,57,39,74,45,89,39);
                glint(80,19,9,gold);glint(21,61,6,gold);
            }
            case "twerk" -> {
                limb(false,true,42,55,55,71,43,86);
                limb(false,false,33,57,34,72,20,82);
                torso(38,55,58,43);head(72,29,.45,1);
                limb(true,false,56,43,64,58,54,69);
                ray(19,40,12,35);ray(17,50,8,52);
            }
            case "waving" -> {
                limb(true,true,31,42,19,52,13,66);
                person(-8,1,1);
                limb(true,false,53,40,72,46,78,23);
                ray(67,21,64,15);ray(74,11,75,6);ray(88,16,93,12);
            }
            default -> throw new IllegalArgumentException(action);
        }
    }
    public static void main(String[] args) throws IOException {
        if(args.length!=1)throw new IllegalArgumentException("Expected an output directory");
        Path root=Path.of(args[0]);
        for(String module:new String[]{"emotecraft","pal","bend"}){
            Marks logo=new Marks(400);
            logo.avatar(module);
            logo.save(root.resolve("avatars/"+module+".png"));
        }
        Marks logo=new Marks(256);
        logo.avatar("emotecraft");
        logo.save(root.resolve("emotecraft_mod_logo.png"));
        for(String key:new String[]{"backflip","clap","club_penguin_dance","crying","here","kazotsky_kick",
                "palm","point","roblox_potion_dance","twerk","waving"}){
            Marks icon=new Marks(256);
            icon.icon(key);
            icon.save(root.resolve("emotes/"+key+".png"));
        }
    }
}
