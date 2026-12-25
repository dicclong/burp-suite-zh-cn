import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import javax.swing.*;
import javax.swing.text.JTextComponent;

public final class SwingLocale {
    private final Map<String,String> words=new HashMap<>();
    private final Map<Pattern,String> dynamic=new LinkedHashMap<>();
    private final Set<Component> seen=Collections.newSetFromMap(new WeakHashMap<>());
    private int rows;
    public SwingLocale(Path path) throws Exception {
        for(String line:Files.readAllLines(path)){
            if(line.startsWith("\uFEFF")) line=line.substring(1);
            int i=line.indexOf('\t');
            if(i<1 || line.startsWith("#") || i==line.length()-1) continue;
            String key=line.substring(0,i), value=line.substring(i+1);
            rows++;
            if(value.matches(".*[$][0-9].*")){
                // Restrict dynamic matches to short, simple expressions.
                if(key.length()<90 && !key.contains(".*.*") && !key.contains(")+") && !key.contains(")*"))
                    try{dynamic.put(Pattern.compile(key),value);}catch(PatternSyntaxException ignored){}
            } else words.put(key,value);
        }
        System.err.printf("SwingLocale: %d rows, %d distinct labels, %d dynamic patterns%n",rows,words.size(),dynamic.size());
    }
    String translate(String s){
        if(s==null || s.isBlank() || s.length()>180 || s.contains("<") || s.contains("（") ||
           s.chars().anyMatch(c->c>=0x4e00 && c<=0x9fff)) return s;
        String k=s.strip(), v=words.get(k);
        if(v==null && k.length()<90) for(var rule:dynamic.entrySet()){
            Matcher m=rule.getKey().matcher(k);
            if(m.matches()){
                try{v=m.replaceFirst(rule.getValue());}catch(IllegalArgumentException|IndexOutOfBoundsException ex){return s;}
                break;
            }
        }
        if(v==null || v.equals(k) || v.contains("<"))return s;
        if(!v.contains(k))v+="（"+k+"）";
        int pos=s.indexOf(k);
        return s.substring(0,pos)+v+s.substring(pos+k.length());
    }
    private void update(Component c){
        if(c instanceof AbstractButton b){
            if(b.getAction()!=null && b.getAction().getValue(Action.ACTION_COMMAND_KEY)==null && b.getActionCommand()==null)return;
            String old=b.getText(), t=translate(old);
            if(!Objects.equals(old,t)){
                if(Objects.equals(b.getActionCommand(),old))b.setActionCommand(old);
                b.setText(t);
            }
        }else if(c instanceof JLabel l){
            String t=translate(l.getText());if(!Objects.equals(t,l.getText()))l.setText(t);
        }else if(c instanceof JTabbedPane p){
            for(int i=0;i<p.getTabCount();i++){
                String t=translate(p.getTitleAt(i));if(!Objects.equals(t,p.getTitleAt(i)))p.setTitleAt(i,t);
            }
        }
    }
    private void visit(Component c){
        if(c instanceof JTextComponent || c instanceof JTable || c instanceof JTree ||
           c instanceof JList || c instanceof CellRendererPane || c instanceof JComboBox)return;
        if((c instanceof JLabel || c instanceof AbstractButton || c instanceof JTabbedPane) && seen.add(c)){
            c.addPropertyChangeListener(e->{
                String n=e.getPropertyName();
                if("text".equals(n)||"indexForTitle".equals(n))EventQueue.invokeLater(()->update(c));
            });
            update(c);
        }
        if(c instanceof Container box)for(Component child:box.getComponents())visit(child);
    }
    public void install(){
        Toolkit.getDefaultToolkit().addAWTEventListener(e->{
            if(e instanceof ContainerEvent a && a.getID()==ContainerEvent.COMPONENT_ADDED)
                EventQueue.invokeLater(()->{visit(a.getChild());if(a.getContainer() instanceof JTabbedPane p)update(p);});
            if(e instanceof WindowEvent w && w.getID()==WindowEvent.WINDOW_OPENED)visit(w.getWindow());
        },AWTEvent.CONTAINER_EVENT_MASK|AWTEvent.WINDOW_EVENT_MASK);
        EventQueue.invokeLater(()->{for(Window w:Window.getWindows())visit(w);});
    }
    private static Path dictionary(String arg)throws Exception{
        return arg==null||arg.isBlank()?Path.of(SwingLocale.class.getProtectionDomain().getCodeSource().getLocation().toURI()).resolveSibling("cn.txt"):Path.of(arg);
    }
    public static void premain(String arg){
        try{SwingLocale locale=new SwingLocale(dictionary(arg));EventQueue.invokeLater(locale::install);}
        catch(Exception e){System.err.println("SwingLocale disabled: "+e);}
    }
    public static void main(String[] args)throws Exception{
        SwingLocale locale=new SwingLocale(dictionary(args.length==0?null:args[0]));
        SwingUtilities.invokeAndWait(()->{
            JPanel panel=new JPanel();
            JMenu menu=new JMenu("Help");panel.add(menu);
            JButton button=new JButton("Cancel");panel.add(button);
            JTabbedPane tabs=new JTabbedPane();tabs.addTab("Dashboard",new JPanel());panel.add(tabs);
            JTextField input=new JTextField("Save",8);panel.add(input);
            JLabel status=new JLabel("Hiding 4xx responses");panel.add(status);
            locale.visit(panel);
            System.out.println(menu.getText()+" / "+button.getText()+" / "+tabs.getTitleAt(0)+" / "+status.getText());
            if(!menu.getText().equals("帮助（Help）") || !button.getText().equals("取消（Cancel）") ||
               !"Cancel".equals(button.getActionCommand()) || !"Save".equals(input.getText()) ||
               !tabs.getTitleAt(0).equals("仪表盘（Dashboard）") || !status.getText().contains("隐藏"))throw new AssertionError();
            if(!GraphicsEnvironment.isHeadless()){
                JFrame frame=new JFrame("SwingLocale · 本地预览");
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                frame.add(panel);frame.pack();frame.setLocationRelativeTo(null);frame.setVisible(true);
            }
        });
    }
}

