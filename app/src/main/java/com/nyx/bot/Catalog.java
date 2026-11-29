package com.nyx.bot;
import java.util.*;
public final class Catalog {
  public static final Map<String,String> GROUP = new LinkedHashMap<>();
  public static final Set<String> PROVIDER = new HashSet<>();
  public static final Set<String> ADAPTED = new HashSet<>(), LIMITED = new HashSet<>();
  public static final Set<String> CORE = new HashSet<>(), DISABLED = new HashSet<>(), EXTERNAL = new HashSet<>();
  static void add(String group,String names){for(String s:names.split(" "))if(!s.isEmpty())GROUP.put(s,group);}
  static void set(Set<String> set,String names){Collections.addAll(set,names.split(" "));}
  static {
    add("도움말","명령어 도움말 help 업데이트 봇상태 연결상태 ping /ping 관리자 기능관리");
    add("AI","아리 엘리 타리 닉스 기억 리셋 이미지 이모티콘 짤 랜덤짤 랜덤애니 랜덤게임 성격 성격목록 성격삭제 궁합 매칭");
    add("검색","날씨 코인 내코인 바낸 김프 달러 mbti");
    add("메시지","답장 프사 프사링 공감 스포일러 봇프로필 방장 운영진 방로그 로그 유령 정보 멘션알림 멘션켜기 멘션끄기 조용모드 방조용모드 완전조용모드");
    add("음악","노래가사 듣기 노래 노래검색 팟캐스트 보이스룸 들어와 나가 보이스룸생성 보이스룸종료 스피커 수락 리듬게임 리듬 아리리듬 리듬랭킹 곡신청");
    for(String[] g:new String[][]{{"홀로라이브","홀로"},{"스텔라이브","스텔"},{"리레볼루션","리레"},{"싸이코드","싸코"}}){add(g[0],g[0]);for(String suffix:new String[]{"기수","멤버","일정","소식","노래","영상","생일","클립","용어"})add(g[0],g[1]+suffix);}
    add("홀로라이브","방송중");
    add("기록","기록동의 내기록삭제 채팅 채팅순위 채팅분석 기분 일상 일상평균 일상순위 기상 취침 루틴 일기 내일기 릴레이소설 목요일 노래추천 노래추천목록 제안 피드백");
    add("포인트","출석 내출석 출석랭킹 출석전체 출석달력 포인트 내포인트 포인트순위 포인트전체순위 홍보 용돈 용돈벌이 일급 민생지원금 송금 선물허용 훔치기");
    add("학습","끝말잇기 한능검 한국사 수학 영어 단어 단어시험 문법 독해");
    add("게임","베팅 ㄷㅂ 하프 올인 슬롯 블랙잭 ㅂㄹ ㅂㄹㅈ 내블랙잭 블랙잭랭킹 크래시 크래쉬 로켓 ㅋㄹㅅ 크래시랭킹 크래시최근 플링코 ㅍㄹㅋ 내플링코 플링코랭킹 플링코최근 아리나이트 나이트랭킹 2048 플래피 플래피버드 러시안룰렛 참여 시작 빵 체스 체스분석 장기 장기분석 오목 오목분석");
    add("굿즈","자판기 자판기목록 뽑기 굿즈 내굿즈 무기상점 무기정보 구매 무기강화 무기강화5 무기판매");
    add("꾸미기","포인트상점 꾸미기미리보기 꾸미기구매 꾸미기선물 내꾸미기 꾸미기장착 꾸미기해제 꾸미기전체해제 코디저장 코디 아이템사용 트리 트리꾸미기 내트리편지 트리알림 트리숲");
    add("구독","충전 상점 멤버십 그림선물 선물 간식 후원자 명예의전당 신청 연장 체험 신청승인 방이전 방이전취소 참여코드");
    add("모의주식","주식 조회 상세 매수 일괄매수 일괄매수P 지정가매수 지정가매도 스탑매수 스탑매도 스탑리밋매수 스탑리밋매도 익절손절 주문 주문취소 거래내역 매도 전량매도 내주식 가치 포트폴리오 손익표 지갑 차트 시장현황 주식랭킹 관심종목 관심추가 관심삭제 가격알림 가격알림목록 가격알림취소");
    add("커뮤니티","랜덤채팅 승낙 랜챗상태 랜챗연장 랜챗종료 차단 차단해제 등록 나 수정 삭제 목록 자동매칭 찾기 프로필궁합 이상형 프로필이미지 매칭차단 매칭차단해제 차단목록 프로필도움말 에스크 asked 내질문 받은질문 에스크알림 인증 로그아웃 에스크도움말");
    add("마피아","마피아 준비 투표 찬성 반대");
    add("관리","경고수치 클래식동기화");
    add("기록","일기삭제 기분삭제 내데이터삭제 제안목록");
    add("포인트","홍보삭제");
    add("꾸미기","트리편지");
    set(CORE,"명령어 도움말 help 업데이트 봇상태 연결상태 ping /ping 관리자 기능관리 아리 엘리 타리 닉스 기억 리셋 mbti 기록동의 내기록삭제 채팅 채팅순위 채팅분석 기상 취침 루틴 릴레이소설 노래추천 노래추천목록 출석 내출석 출석랭킹 출석달력 포인트 내포인트 포인트순위 일급 민생지원금 송금 선물허용 수학 영어 한능검 한국사 단어 단어시험 문법 독해 끝말잇기 2048 자판기 자판기목록 뽑기 굿즈 내굿즈 무기상점 무기정보 구매 무기강화 무기강화5 무기판매 포인트상점 꾸미기미리보기 꾸미기구매 내꾸미기 꾸미기장착 꾸미기해제 꾸미기전체해제 코디저장 코디 트리 트리꾸미기 주식 관심종목 관심추가 관심삭제 경고수치");
    set(DISABLED,"훔치기 베팅 ㄷㅂ 하프 올인 슬롯 블랙잭 ㅂㄹ ㅂㄹㅈ 내블랙잭 블랙잭랭킹 크래시 크래쉬 로켓 ㅋㄹㅅ 크래시랭킹 크래시최근 플링코 ㅍㄹㅋ 내플링코 플링코랭킹 플링코최근 러시안룰렛 참여 시작 빵 랜덤채팅 승낙 랜챗상태 랜챗연장 랜챗종료 차단 차단해제 등록 나 수정 삭제 목록 자동매칭 찾기 프로필궁합 이상형 프로필이미지 매칭차단 매칭차단해제 차단목록 프로필도움말 충전 멤버십 그림선물 선물 후원자 명예의전당 프사 프사링 봇프로필 방로그 로그 유령 정보");
    for(String c:GROUP.keySet())if(Arrays.asList("검색","음악","모의주식","홀로라이브","스텔라이브","리레볼루션","싸이코드","메시지").contains(GROUP.get(c)))EXTERNAL.add(c);
    set(EXTERNAL,"이미지 이모티콘 짤 랜덤짤 랜덤애니 랜덤게임 체스 체스분석 장기 장기분석 오목 오목분석");
    set(CORE,"기분 일상 일상평균 일기 내일기 일기삭제 기분삭제 내데이터삭제 홍보 홍보삭제 용돈 용돈벌이 제안 피드백 제안목록 트리알림 트리숲 내트리편지 트리편지 꾸미기선물 아이템사용 간식 곡신청 조용모드 멘션알림 멘션켜기 멘션끄기 스포일러 아리나이트 나이트랭킹 플래피 플래피버드 목요일 리듬게임 리듬 아리리듬 리듬랭킹 마피아 투표 준비 찬성 반대 조회 상세 매수 일괄매수 일괄매수P 지정가매수 지정가매도 스탑매수 스탑매도 스탑리밋매수 스탑리밋매도 익절손절 주문 주문취소 거래내역 매도 전량매도 내주식 가치 포트폴리오 손익표 지갑 차트 시장현황 가격알림 가격알림목록 가격알림취소 주식랭킹 출석전체 포인트전체순위");
    set(ADAPTED,"아리 엘리 타리 닉스 기억 주식 조회 상세 매수 일괄매수 일괄매수P 지정가매수 지정가매도 스탑매수 스탑매도 스탑리밋매수 스탑리밋매도 익절손절 주문 주문취소 거래내역 매도 전량매도 내주식 가치 포트폴리오 손익표 지갑 차트 시장현황 가격알림 가격알림목록 가격알림취소 주식랭킹 자판기 자판기목록 뽑기 무기강화 무기강화5 무기상점 무기판매 아리나이트 플래피 플래피버드 리듬게임 리듬 아리리듬 리듬랭킹 마피아 투표 준비 찬성 반대 목요일 용돈 용돈벌이 홍보 출석전체 포인트전체순위 조용모드 멘션알림 멘션켜기 멘션끄기 스포일러 트리알림 내트리편지 트리편지");
    set(LIMITED,"아리 엘리 타리 닉스 기억 관리자 기능관리 경고수치");
    CORE.remove("경고수치"); EXTERNAL.add("경고수치");
    set(CORE,"내코인 노래가사 노래검색");
    set(ADAPTED,"내코인 노래가사 노래검색");
    set(PROVIDER,"날씨 달러 코인 바낸 김프");
    set(LIMITED,"주식랭킹 찬성 반대");
    DISABLED.removeAll(CORE);
  }
  public static String status(String c){return PROVIDER.contains(c)?"옵션 연동 (외부 연동 필요: 기본 꺼짐)":LIMITED.contains(c)&&CORE.contains(c)?"제한/안내":CORE.contains(c)?(ADAPTED.contains(c)?"로컬 대체 구현":"로컬 구현"):DISABLED.contains(c)?"비활성":EXTERNAL.contains(c)?"외부 연동 필요":"추가 구현 필요";}
  public static String help(String q){StringBuilder b=new StringBuilder("🩵 Nyx V2.4 · 명령어 "+GROUP.size()+"개\n");int n=0;
    for(Map.Entry<String,String> e:GROUP.entrySet()){if(q.isEmpty()?!(CORE.contains(e.getKey())||PROVIDER.contains(e.getKey())):!e.getKey().contains(q)&&!e.getValue().contains(q))continue;b.append("!").append(e.getKey()).append(" · ").append(status(e.getKey())).append("\n");if(++n>=100){b.append("더 보기: !명령어 [분류/키워드]");break;}}
    return n==0?"검색 결과 없음":b.toString();
  }
}
