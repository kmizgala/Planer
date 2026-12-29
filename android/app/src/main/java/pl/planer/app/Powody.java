package pl.planer.app;

import java.util.*;

/** Zachęty do picia wody: dopasowane do pory dnia, do twoich celów (rzeźba, angielski, energia) i do stanu licznika. */
final class Powody {
  private static final Random R = new Random();

  static String losuj(String label, int count, int goal) {
    int left = goal - count;
    if (left > 0 && R.nextInt(100) < 30) return licznik(left);
    List<String> pool = new ArrayList<>(Arrays.asList(OGOLNE));
    String l = label == null ? "" : label.toLowerCase(new Locale("pl"));
    String[] own = l.contains("start") ? START : l.contains("przed:") ? PRZED : l.contains("po:") ? PO
        : l.contains("powrocie") ? POWROT : l.contains("ostatnia") ? WIECZOR : new String[0];
    // pory dnia mają pierwszeństwo: ich wpisy trafiają do losowania trzykrotnie
    for (int i = 0; i < 3; i++) pool.addAll(Arrays.asList(own));
    pool.removeIf(s -> s.contains("punkt") || s.contains("nagrod") || s.contains("bonus"));
    return pool.get(R.nextInt(pool.size()));
  }

  private static String szklanki(int n) { return n == 1 ? "szklanka" : n < 5 ? "szklanki" : "szklanek"; }

  private static String licznik(int left) {
    switch (R.nextInt(2)) {
      case 0: return left == 1 ? "Ostatnia szklanka i masz komplet." : "Zostało " + left + " " + szklanki(left) + " do kompletu.";
      default: return left == 1 ? "Jedna szklanka dzieli cię od zamknięcia dzisiejszego celu." : "Cel dziś: jeszcze " + left + " " + szklanki(left) + ". To zajmie około minuty każda.";
    }
  }

  static final String[] START = {
    "Po nocy organizm zaczyna dzień lekko odwodniony. Szklanka wody to najprostszy start.",
    "Zanim sięgniesz po kawę, wypij szklankę wody. Pierwszy punkt dnia zdobyty w 30 sekund.",
    "Pierwsza szklanka zrobiona to łatwiejsze kolejne: najtrudniej jest zacząć.",
    "Zacznij dzień od jednej małej wygranej. Szklanka wody i masz ją już na koncie.",
    "Rano najłatwiej zbudować nawyk: nic jeszcze cię nie rozproszyło.",
    "Dobry dzień zaczyna się od prostych rzeczy. Woda, potem reszta planu.",
    "Rano wypita szklanka pomaga złapać rytm na cały dzień.",
    "Postaw szklankę przy czajniku albo ekspresie. Kawa przypomni ci o wodzie.",
  };

  static final String[] PRZED = {
    "Dobrze nawodnione mięśnie pracują lepiej. Szklanka teraz, a trening będzie mocniejszy.",
    "Zmęczenie na treningu często bierze się z braku wody, a nie z braku formy.",
    "Wypij teraz, żeby nie dławić się pod koniec treningu.",
    "Szklanka przed ruchem pomaga utrzymać siłę do ostatniej serii.",
    "Rzeźba powstaje z treningu, ale trening wychodzi lepiej z wodą w organizmie.",
    "Pocisz się na treningu, więc zacznij z zapasem. Jedna szklanka teraz.",
    "Mniej przerw na odpoczynek, więcej powtórzeń: zacznij od wody.",
    "Zanim założysz buty, wypij szklankę. Będziesz zadowolona z siebie po treningu.",
    "Nawodnienie to część treningu, nie dodatek.",
    "Dobra forma na parkiecie albo basenie zaczyna się dziś, od szklanki.",
  };

  static final String[] PO = {
    "Przed chwilą się spociłaś, uzupełnij płyny. Regeneracja zaczyna się od szklanki wody.",
    "Mięśnie odbudowują się lepiej, gdy dostają wystarczająco wody.",
    "Po treningu pragnienie bywa mylone z głodem. Najpierw szklanka, potem decyzja o jedzeniu.",
    "Zrobiłaś ruch, teraz zrób ten drugi krok: wypij szklankę.",
    "Trening jest za tobą. Dokończ go szklanką wody.",
    "Uzupełnij to, co wypociłaś, a jutro będziesz mniej obolała.",
    "Jedna szklanka po ruchu i kolejny punkt do twojego dziennego wyniku.",
    "Wypij, zanim zrobisz cokolwiek innego. To zajmie chwilę.",
  };

  static final String[] POWROT = {
    "Wróciłaś z pracy. Zanim zrobisz cokolwiek, wypij szklankę wody, jako sygnał, że zaczyna się twój czas.",
    "Po pracy łatwo sięgnąć po przekąskę z przyzwyczajenia. Najpierw szklanka wody.",
    "W pracy często zapominamy pić. Uzupełnij dzisiaj, zanim zrobi się wieczór.",
    "Zanim wezmiesz się za naukę czy trening, wypij szklankę. Głowa będzie ci wdzięczna.",
    "Szklanka teraz, a wieczorny plan pójdzie łatwiej.",
    "Odświeżenie po całym dniu: woda, chwila oddechu, dalej.",
  };

  static final String[] WIECZOR = {
    "Ostatnia szansa na dziś, żeby zamknąć cel i zgarnąć punkty.",
    "Wypij ją teraz, żebyś przed snem nie musiała nadrabiać.",
    "Zamknij dzień z czystym sumieniem: jedna szklanka i cel zaliczony.",
    "Nie kończ dnia z długiem wobec samej siebie. Szklanka, gotowe.",
    "Dziś zrobiłaś już sporo. Ta szklanka to ostatni krok.",
    "Wieczorna szklanka wody to też nawyk, który wzmacnia kolejne dni.",
  };

  static final String[] OGOLNE = {
    // sylwetka
    "Woda nie ma kalorii i pomaga ci wytrzymać do kolejnego posiłku bez podjadania.",
    "Pragnienie łatwo pomylić z głodem. Szklanka wody pomoże ci to sprawdzić.",
    "Zamiana słodkiego napoju na wodę to kilkadziesiąt kalorii mniej bez wysiłku.",
    "Rzeźba to deficyt, trening i regeneracja, a w każdym z nich pomaga woda.",
    "Szklanka wody przed posiłkiem pomaga ocenić, czy naprawdę jesteś głodna.",
    "Jesz sporo białka, więc dołóż wodę. Organizm lepiej radzi sobie z przetwarzaniem.",
    "Błonnik z warzyw i strączków działa lepiej z wodą. Twoje jelita to docenią.",
    "Twoje cele sylwetkowe wymagają tysiąca małych decyzji. To jest jedna z najłatwiejszych.",
    "Dobre nawodnienie to mniej uczucia ciężkości i mniej zmęczenia w ciągu dnia.",
    "Woda wspiera spalanie i regenerację, czyli to, nad czym teraz pracujesz.",
    // nauka, skupienie
    "Chcesz zdać na C1? Mózg uczy się lepiej, gdy jest nawodniony.",
    "Szklanka wody i wracasz do angielskiego ze świeższą głową.",
    "Zmęczenie przy nauce często mija po wodzie. Spróbuj, zanim sięgniesz po kawę.",
    "Nowe słówka wchodzą łatwiej, gdy nie walczysz z bólem głowy z odwodnienia.",
    "Koncentracja spada przy nawet lekkim odwodnieniu. Napij się, zanim usiądziesz do nauki.",
    "Hiszpański i angielski lubią świeży umysł. Jedna szklanka go ci da.",
    "Utknęłaś nad zadaniem? Przerwa na szklankę wody bywa lepsza niż siłowanie się dalej.",
    "Dłużej utrzymasz uwagę, jeśli dasz mózgowi to, czego potrzebuje.",
    // energia i nastrój
    "Spadek energii po południu to często zwykłe pragnienie. Sprawdź to wodą.",
    "Mniej zmęczenia, lepszy humor, jaśniejsza głowa: tyle daje szklanka wody.",
    "Zanim sięgniesz po kawę, napij się wody. Czasem to wystarcza.",
    "Ból głowy z odwodnienia jest częstszy, niż się wydaje. Zapobiegnij mu.",
    "Lepszy nastrój zaczyna się od podstaw: woda, sen, ruch.",
    "Jeśli czujesz się dziś trochę gorzej, napij się. Dla organizmu to prosty reset.",
    // skóra, ciało
    "Skóra lubi nawodnienie. To najtańsza pielęgnacja, jaką masz.",
    "Mocz jasny jak słomka oznacza, że jesteś dobrze nawodniona. Jak dziś?",
    "Stawy i mięśnie lepiej znoszą ruch, gdy organizm ma dość wody.",
    "Ogrzewane mieszkanie wysusza powietrze i ciebie. Uzupełnij to szklanką.",
    "Zimą też się pije. Szklanka wody z cytryną albo imbirem liczy się tak samo.",
    // gra i punkty
    "To +3 punkty za jedną szklankę. Najszybsze punkty dnia.",
    "Szklanka wody to najprostsze zadanie na dzisiejszej liście.",
    "Seria dobrych dni składa się z małych decyzji. Ta zajmie 20 sekund.",
    "Nawyk buduje się powtarzaniem. Każda szklanka to jedno powtórzenie.",
    "Kiedy wypijesz 6 szklanek, dostajesz bonus. Dasz radę, bo robisz to już od jakiegoś czasu.",
    "Dziś możesz zdobyć łącznie 28 punktów za wodę. Każda szklanka się liczy.",
    "Punkty za wodę wpadają do tej samej puli co nagrody. Szklanka to krok do twojej nagrody.",
    "Mały krok, który nic cię nie kosztuje, a dodaje punktów i zdrowia.",
    "Nie musisz być zmotywowana. Wystarczy, że wstaniesz i napełnisz szklankę.",
    "Zrób to teraz, zanim zapomnisz. Za minutę możesz o tym zapomnieć.",
    // zdrowie
    "Woda pomaga nerkom usuwać z organizmu to, co zbędne.",
    "Regularne picie wspiera trawienie i pracę jelit.",
    "Nawodnienie wspiera krążenie, a przy wysiłku serce ma wtedy łatwiej.",
    "Zdrowe nawyki wchodzą w krew, gdy są proste. Szklanka wody jest najprostsza.",
    "Twoje ciało to w ponad połowie woda. Warto ją uzupełniać.",
    "Pij małymi porcjami w ciągu dnia: lepiej się wchłania niż duża szklanka raz dziennie.",
    // wsparcie
    "Zasługujesz na to, żeby o siebie zadbać. Zacznij od szklanki wody.",
    "Zadbaj o siebie tak, jak zadbałabyś o kogoś, kogo lubisz. Podaj sobie wodę.",
    "Nawet jeśli dzień był nieidealny, ta jedna rzecz może się udać.",
    "Dziś nie musi być perfekcyjnie. Wystarczy jedna szklanka więcej niż wczoraj.",
    "Przyszła ty będzie ci wdzięczna za nawyk, który budujesz dziś.",
    "Małe rzeczy robione codziennie zmieniają więcej niż wielkie postanowienia.",
  };
}
