package com.nyx.bot;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.*;
import java.util.UUID;

public final class DesktopMain {
 private final Color bg=new Color(17,25,44), panel=new Color(37,51,75), fg=new Color(232,240,252), cyan=new Color(113,230,243);
 private DesktopStore store; private DesktopEventRouter router; private boolean busy;
 private final JFrame frame=new JFrame("Nyx Bot | Windows Preview");
 private final JTextArea rooms=new JTextArea(5,30), users=new JTextArea(4,30), transcript=new JTextArea(14,50);
 private final JTextField room=new JTextField("test-room"), sender=new JTextField("tester"), text=new JTextField("닉스야 출석해줘");
 private final JComboBox<String> origin=new JComboBox<>(new String[]{"다른 사용자","내 메시지","봇 출력"});
 private final JLabel result=new JLabel("로컬 테스트 준비");
 public static void main(String[] args){
  SwingUtilities.invokeLater(()->{try{new DesktopMain().show();}catch(Exception e){JOptionPane.showMessageDialog(null,"Nyx 초기화 실패: "+e.getClass().getSimpleName(),"Nyx",JOptionPane.ERROR_MESSAGE);}});
 }
 private void show() throws Exception{
  String local=System.getenv("LOCALAPPDATA");
  Path root=local==null?Paths.get(System.getProperty("user.home"),".nyx-preview"):Paths.get(local,"NyxBotPreview");
  store=new DesktopStore(root.resolve("local.properties"));router=new DesktopEventRouter(new Engine(store));
  rooms.setText(store.get("desktop.rooms","test-room"));users.setText(store.get("desktop.users",""));configure();
  UIManager.put("Label.font",new Font("Dialog",Font.PLAIN,14));
  UIManager.put("Button.font",new Font("Dialog",Font.PLAIN,14));
  frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);frame.setMinimumSize(new Dimension(800,640));frame.setSize(960,760);
  JPanel main=new JPanel(new BorderLayout(12,12));main.setBackground(bg);main.setBorder(new EmptyBorder(18,18,18,18));
  JPanel head=new JPanel(new GridLayout(3,1,0,3));head.setOpaque(false);
  JLabel title=label("NYX  /  WINDOWS",30);title.setForeground(cyan);head.add(title);
  head.add(label("0.4.1   |   LOCAL FEATURE LAB",14));head.add(label("실제 카카오톡 연결 없음 · KiwiTalk 미연동 · 입력한 테스트 메시지만 처리",14));main.add(head,BorderLayout.NORTH);
  JTabbedPane tabs=new JTabbedPane();tabs.addTab("테스트 콘솔",console());tabs.addTab("허용 방 설정",settings());tabs.addTab("외부 데이터 / AI",providers());tabs.addTab("명령어 카탈로그",catalog());main.add(tabs,BorderLayout.CENTER);
  result.setForeground(cyan);main.add(result,BorderLayout.SOUTH);frame.setContentPane(main);frame.setLocationRelativeTo(null);frame.setVisible(true);
 }
 private JLabel label(String s,int size){JLabel l=new JLabel(s);l.setForeground(fg);l.setFont(new Font("Dialog",Font.PLAIN,size));return l;}
 private JPanel surface(){JPanel p=new JPanel();p.setBackground(bg);p.setBorder(new EmptyBorder(12,12,12,12));return p;}
 private void style(JTextArea a){a.setBackground(panel);a.setForeground(fg);a.setCaretColor(fg);a.setFont(new Font("Dialog",Font.PLAIN,14));a.setLineWrap(true);a.setWrapStyleWord(true);}
 private JPanel console(){
  JPanel p=surface();p.setLayout(new BorderLayout(10,10));JPanel fields=new JPanel(new GridLayout(4,2,8,8));fields.setOpaque(false);
  fields.add(label("방 ID",14));fields.add(room);fields.add(label("발신자 ID",14));fields.add(sender);fields.add(label("메시지 출처",14));fields.add(origin);fields.add(label("테스트 발화",14));fields.add(text);p.add(fields,BorderLayout.NORTH);
  style(transcript);transcript.setEditable(false);transcript.setText("Nyx 로컬 테스트 콘솔\n카카오톡에 메시지를 전송하지 않습니다.\n");p.add(new JScrollPane(transcript),BorderLayout.CENTER);
  JPanel controls=new JPanel(new FlowLayout(FlowLayout.RIGHT));controls.setOpaque(false);
  JButton clear=new JButton("화면 지우기");clear.addActionListener(v->transcript.setText(""));controls.add(clear);JButton send=new JButton("로컬 이벤트 실행");send.addActionListener(v->handle());controls.add(send);text.addActionListener(v->handle());p.add(controls,BorderLayout.SOUTH);return p;
 }
 private JPanel settings(){
  JPanel p=surface();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
  p.add(label("허용 방 ID — 한 줄에 하나, 빈 목록이면 모두 차단",15));style(rooms);p.add(new JScrollPane(rooms));p.add(Box.createVerticalStrut(12));
  p.add(label("허용 발신자 ID — 선택, 정확히 일치하는 경우만",15));style(users);p.add(new JScrollPane(users));p.add(Box.createVerticalStrut(12));
  JButton save=new JButton("저장하고 적용");save.addActionListener(v->{if(busy){result.setText("처리 중 · 완료 후 저장");return;}try{configure();store.put("desktop.rooms",rooms.getText());store.put("desktop.users",users.getText());result.setText("허용 목록 저장 완료");}catch(Exception e){result.setText("저장 실패");}});p.add(save);return p;
 }
 private void configure(){router.configure(rooms.getText(),users.getText());}
 private JPanel catalog(){
  JPanel p=surface();p.setLayout(new BorderLayout(8,8));p.add(label(Catalog.GROUP.size()+" 등록 · "+Catalog.CORE.size()+" 로컬 처리 별칭 (대체/안내 포함)",15),BorderLayout.NORTH);
  DefaultTableModel model=new DefaultTableModel(new Object[]{"명령어","분류","구현 상태"},0){public boolean isCellEditable(int r,int c){return false;}};
  Catalog.GROUP.forEach((k,v)->model.addRow(new Object[]{"!"+k,v,Catalog.status(k)}));
  JTable table=new JTable(model);table.setAutoCreateRowSorter(true);table.setRowHeight(26);p.add(new JScrollPane(table));return p;
 }
 private JPanel providers(){
  JPanel p=surface();p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
  p.add(label("외부 데이터는 기본 꺼짐 · 조회 요청에 도시/종목만 전송",15));
  JCheckBox publicData=new JCheckBox("Open-Meteo / Frankfurter / Upbit / Binance 조회 허용",Boolean.parseBoolean(store.get("desktop.publicData","false")));publicData.setOpaque(false);publicData.setForeground(fg);p.add(publicData);p.add(Box.createVerticalStrut(12));
  p.add(label("선택형 로컬 Ollama AI — PC에서 별도로 실행해야 함",15));
  p.add(label("모델 이름을 직접 지정 (예: 설치된 모델의 정확한 이름). 비워두면 비활성.",13));
  JTextField model=new JTextField(store.get("desktop.aiModel",""));model.setMaximumSize(new Dimension(Integer.MAX_VALUE,32));p.add(model);p.add(Box.createVerticalStrut(12));
  JButton save=new JButton("외부 서비스 설정 저장");save.addActionListener(v->{if(busy){result.setText("처리 중 · 완료 후 저장");return;}String m=model.getText().strip();if(!m.isEmpty()&&!m.matches("[A-Za-z0-9_.:/-]{1,100}")){result.setText("모델 이름 오류");return;}try{store.put("desktop.publicData",String.valueOf(publicData.isSelected()));store.put("desktop.aiModel",m);result.setText("서비스 설정 저장 완료");}catch(Exception ex){result.setText("저장 실패");}});p.add(save);return p;
 }
 private void handle(){
  if(busy){result.setText("명령어 처리 중");return;}
  var event=new DesktopEventRouter.Event(UUID.randomUUID().toString(),room.getText().strip(),sender.getText().strip(),text.getText(),DesktopEventRouter.Origin.values()[origin.getSelectedIndex()],System.currentTimeMillis());
  busy=true;result.setText("처리 중...");
  new SwingWorker<DesktopEventRouter.Result,Void>(){
   protected DesktopEventRouter.Result doInBackground(){return router.handle(event);}
   protected void done(){try{var response=get();result.setText(response.state());transcript.append("\n["+event.room()+" / "+event.sender()+"] "+event.text()+"\n"+response.state()+"\n"+(response.reply()==null?"":response.reply()+"\n"));
    if(transcript.getDocument().getLength()>30000)transcript.replaceRange("",0,10000);transcript.setCaretPosition(transcript.getDocument().getLength());
   }catch(Exception e){result.setText("처리 실패: "+e.getClass().getSimpleName());}finally{busy=false;}}
  }.execute();
 }
}
