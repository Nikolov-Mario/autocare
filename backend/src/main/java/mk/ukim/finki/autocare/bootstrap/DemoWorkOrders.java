package mk.ukim.finki.autocare.bootstrap;

import java.util.List;

import static mk.ukim.finki.autocare.bootstrap.DemoWorkOrder.booking;

/**
 * The demo work orders that the {@code dev} profile adds to an empty database, for the demo vehicles: 73 whose car has
 * been in the shop and 38 bookings whose car hasn't, with days counted from today (see {@link DemoTimeline}). The
 * review checklist relies on some of them:
 * <ul>
 *   <li>History: 50 completed ones over the past 12 months, by every mechanic and the admin, with the mileage rising
 *       from visit to visit. They come first, one car after the other, so the first ones are SK 1234 AB's: five
 *       completed visits, the last one at 152 300 km, and then a cancelled one with another car's mileage.</li>
 *   <li>SK 6642 BD's last visit was reopened and completed again two days later.</li>
 *   <li>SK 2754 AR's first visit was done for Чедомир Пешевски, who owned it before Снежана Трајановска.</li>
 *   <li>BT 5555 CD, which is inactive, has a completed one.</li>
 *   <li>3 cancelled ones, SK 1234 AB's included.</li>
 *   <li>In the shop now: 17, each for a different car. 7 are open, 4 of those without a mechanic, 6 in progress and 4
 *       waiting for parts. 3 more were completed today. Александар Трајков has two cars there; SK 1234 AB and Зоран
 *       Димовски's cars aren't there.</li>
 *   <li>Booked for today: two that arrived (SK 2049 CN and SK 1414 AS), one cancelled, one no-show and two still to
 *       come. Around today, some 30 bookings this week and next.</li>
 *   <li>Marko has several bookings: SK 6309 BL's was for yesterday and isn't marked yet, and SK 1599 CK's is weeks
 *       ahead. The next working day at 08:30 has two different cars.</li>
 *   <li>Арбен Шабани has one car in the shop and two bookings. TE 3380 AC came a day before it was booked for. SK 1234
 *       AB and Зоран Димовски's cars have no open bookings.</li>
 * </ul>
 * 12 vehicles have no work orders, so they can be deleted.
 */
final class DemoWorkOrders {

    private static final String MARKO = "marko";
    private static final String STEFAN = "stefan";
    private static final String DEJAN = "dejan";
    private static final String GORAN = "goran";
    private static final String ADMIN = DataInitializer.ADMIN_USERNAME;

    private static final String OIL = "Масло 5W-30 (литри)";
    private static final String OIL_FILTER = "Филтер за масло";
    private static final String AIR_FILTER = "Филтер за воздух";
    private static final String CABIN_FILTER = "Филтер за кабина";
    private static final String FUEL_FILTER = "Филтер за гориво";
    private static final String FRONT_PADS = "Предни плочки (комплет)";
    private static final String REAR_PADS = "Задни плочки (комплет)";
    private static final String FRONT_DISCS = "Предни дискови";
    private static final String BRAKE_FLUID = "Течност за кочници (литри)";
    private static final String COOLANT = "Антифриз (литри)";

    static final List<DemoWorkOrder> ALL = List.of(
            // SK 1234 AB, Ана Петровска's Golf
            visit("SK 1234 AB", 291, GORAN, 138_900, "Редовен сервис",
                    "Сменето масло и филтри. Проверени кочници и светла, сè е во ред.")
                    .part(OIL, "4").part(OIL_FILTER, "1").part(AIR_FILTER, "1"),
            visit("SK 1234 AB", 214, MARKO, 142_650, "Чкрипи при кочење",
                    "Сменети предни плочки и дискови. Пробно возење, кочи рамномерно.")
                    .part(FRONT_PADS, "1").part(FRONT_DISCS, "2")
                    .notes("Задните плочки се за уште околу 15.000 km."),
            visit("SK 1234 AB", 148, STEFAN, 146_200, "Тешко пали наутро",
                    "Сменет акумулатор. Алтернаторот полни нормално.")
                    .part("Акумулатор 60 Ah", "1"),
            longVisit("SK 1234 AB", 77, 75, MARKO, 149_800, "Чука одзади на нерамен пат",
                    "Сменети задни амортизери и гумички на стабилизаторот.")
                    .part("Заден амортизер", "2").part("Гумичка на стабилизатор", "2"),
            visit("SK 1234 AB", 21, MARKO, 152_300, "Редовен сервис и проверка на кочници",
                    "Сменето масло и филтри, сменети задни плочки, долеана течност за кочници.")
                    .part(OIL, "4.5").part(OIL_FILTER, "1").part(CABIN_FILTER, "1").part(REAR_PADS, "1")
                    .part(BRAKE_FLUID, "0.25")
                    .notes("Клиентката да се потсети за ременот за развод на 160.000 km."),
            new DemoWorkOrder("SK 1234 AB", 14, "10:20", "Замена на предно светло").mechanic(DEJAN)
                    .started(14, "10:45").mileage(210_000)
                    .notes("Налогот е отворен на погрешно возило, затоа е откажан.")
                    .cancelled(14, "11:05"),

            // Зоран Димовски's company cars
            visit("KU 2201 AD", 268, STEFAN, 211_400, "Редовен сервис", "Сменето масло и сите филтри.")
                    .part(OIL, "7").part(OIL_FILTER, "1").part(AIR_FILTER, "1").part(FUEL_FILTER, "1"),
            longVisit("KU 2201 AD", 160, 157, DEJAN, 226_050, "Пролизгува куплунгот",
                    "Сменет комплет куплунг и потисен лежај.")
                    .part("Комплет куплунг", "1").part("Потисен лежај", "1")
                    .notes("Чекан оригинален дел од увозникот."),
            visit("KU 2201 AD", 44, STEFAN, 241_900, "Редовен сервис",
                    "Сменето масло и филтри. Кочниците се на половина.").booked(44, "08:30")
                    .part(OIL, "7").part(OIL_FILTER, "1").part(FUEL_FILTER, "1"),
            visit("KU 2202 AD", 189, MARKO, 98_300, "Вибрира воланот на автопат",
                    "Балансирани тркала и центриран трап."),
            visit("KU 2202 AD", 61, ADMIN, 112_700, "Редовен сервис", "Сменето масло и филтри.")
                    .part(OIL, "5").part(OIL_FILTER, "1").part(AIR_FILTER, "1").part(CABIN_FILTER, "1"),
            visit("KU 3150 BE", 252, GORAN, 287_600, "Не работи греењето", "Сменет термостат, обезвоздушен систем.")
                    .part("Термостат", "1").part(COOLANT, "3.5"),
            longVisit("KU 3150 BE", 133, 128, MARKO, 301_250, "Светка лампичката за моторот",
                    "Дијагностика: EGR вентил. Сменет вентилот, избришани грешки.")
                    .part("EGR вентил", "1").part("Дихтунг за EGR", "1"),
            visit("KU 3150 BE", 33, DEJAN, 313_800, "Меки кочници",
                    "Сменети предни плочки и целата течност за кочници, обезвоздушен систем.").booked(33, "08:30")
                    .part(FRONT_PADS, "1").part(BRAKE_FLUID, "1"),
            visit("KU 4471 AC", 102, STEFAN, 134_500, "Мирис на плин во кабината",
                    "Затегнат приклучок кај испарувачот и сменет филтер за плин. Проверено со детектор, нема истекување.")
                    .part("Филтер за плин", "1"),

            // The rest of the history
            visit("SK 3388 AT", 236, MARKO, 163_900, "Редовен сервис", "Сменето масло и филтри, проверен трап.")
                    .part(OIL, "5.2").part(OIL_FILTER, "1").part(AIR_FILTER, "1"),
            visit("SK 3388 AT", 97, DEJAN, 174_350, "Слаби кочници",
                    "Сменети предни плочки и дискови.")
                    .part(FRONT_PADS, "1").part(FRONT_DISCS, "2"),
            visit("SK 7710 BN", 203, STEFAN, 41_200, "Редовен сервис", "Сменето масло и филтри.")
                    .part(OIL, "3.6").part(OIL_FILTER, "1"),
            visit("SK 7710 BN", 52, STEFAN, 52_800, "Не работи задниот бришач", "Сменет мотор на задниот бришач.")
                    .part("Мотор за бришач", "1"),
            visit("SK 8840 AP", 277, GORAN, 118_700, "Замена на гуми", "Поставени четири гуми, балансирани тркала.")
                    .notes("Старите гуми ги зеде клиентката."),
            visit("SK 8840 AP", 88, MARKO, 131_050, "Редовен сервис",
                    "Сменето масло и филтри. Предните плочки се на крај, препорачана замена.")
                    .part(OIL, "4.5").part(OIL_FILTER, "1").part(FUEL_FILTER, "1"),
            visit("OH 2305 AE", 225, ADMIN, 248_000, "Протекува масло", "Сменет дихтунг на картерот.")
                    .part("Дихтунг за картер", "1").part(OIL, "8"),
            visit("OH 2305 AE", 119, MARKO, 256_400, "Чука напред десно", "Сменет крај на спона, центриран трап.")
                    .part("Крај на спона", "1"),
            longVisit("SK 5106 AL", 246, 238, DEJAN, 87_350, "Не пали", "Сменет анласер.")
                    .part("Анласер", "1")
                    .notes("Делот е половен, нов не се наоѓа."),
            visit("SK 5106 AL", 114, DEJAN, 88_900, "Преварува моторот", "Сменета водена пумпа и ремен.")
                    .part("Водена пумпа", "1").part("Клинест ремен", "1").part(COOLANT, "4"),
            visit("SK 4821 BV", 180, STEFAN, 58_600, "Редовен сервис",
                    "Сменето масло и филтри, проверена хибридната батерија.")
                    .part("Масло 0W-20 (литри)", "3.6").part(OIL_FILTER, "1"),
            visit("SK 4821 BV", 29, MARKO, 67_450, "Пишти при кочење", "Исчистени и подмачкани кочници, плочките се добри.")
                    .booked(29, "09:00"),
            visit("SK 9032 AK", 139, ADMIN, 189_300, "Не се крева прозорецот на возачот", "Сменет механизам за подигање.")
                    .part("Подигач на стакло", "1"),
            visit("SK 6642 BD", 171, MARKO, 142_100, "Редовен сервис", "Сменето масло и филтри.")
                    .part(OIL, "3.75").part(OIL_FILTER, "1").part(FUEL_FILTER, "1"),
            // Reopened two days later, because the text about the work was incomplete.
            visit("SK 6642 BD", 18, STEFAN, 153_600, "Губи моќност на нагорнина",
                    "Сменето црево на турбината и филтер за воздух.").booked(18, "08:00")
                    .part("Црево за турбина", "1").part(AIR_FILTER, "1")
                    .notes("Дополнет текстот за извршената работа.")
                    .corrected(16, "09:10", "09:25"),
            visit("SK 8150 AE", 261, GORAN, 268_800, "Замена на ремен за развод",
                    "Сменет комплет за развод и водена пумпа.")
                    .part("Комплет за развод", "1").part("Водена пумпа", "1").part(COOLANT, "6"),
            visit("SK 8150 AE", 69, DEJAN, 281_300, "Кочи на една страна",
                    "Сменета предна лева челуст и течност за кочници.")
                    .part("Кочиона челуст", "1").part(BRAKE_FLUID, "0.5"),
            visit("BT 3412 AB", 154, MARKO, 121_900, "Редовен сервис", "Сменето масло, филтри и свеќички.")
                    .part(OIL, "3.5").part(OIL_FILTER, "1").part("Свеќичка", "4"),
            visit("BT 1087 AC", 219, STEFAN, 305_200, "Не работи климата", "Наполнет систем со гас, нема истекување."),
            longVisit("BT 1087 AC", 83, 80, ADMIN, 314_750, "Чука одзади", "Сменети задни силен-блокови.")
                    .part("Силен-блок", "4"),
            visit("SK 9981 BA", 196, DEJAN, 22_300, "Прв редовен сервис", "Сменето масло и филтри.")
                    .part("Масло 0W-20 (литри)", "4.2").part(OIL_FILTER, "1"),
            visit("SK 9981 BA", 38, DEJAN, 34_100, "Редовен сервис", "Сменето масло и филтри, ротирани гуми.")
                    .booked(38, "08:30")
                    .part("Масло 0W-20 (литри)", "4.2").part(OIL_FILTER, "1").part(CABIN_FILTER, "1"),
            visit("SK 1599 CK", 209, MARKO, 71_800, "Чкрипи воланот", "Сменет лежај на предниот амортизер.")
                    .part("Лежај за амортизер", "1"),
            visit("SK 1599 CK", 57, STEFAN, 80_250, "Редовен сервис", "Сменето масло и филтри.")
                    .part(OIL, "3.7").part(OIL_FILTER, "1").part(AIR_FILTER, "1"),
            visit("SK 7408 AV", 284, GORAN, 231_500, "Дува издувниот систем", "Сменет среден лонец.")
                    .part("Среден лонец", "1").part("Стега за ауспух", "2"),
            visit("SK 7408 AV", 109, MARKO, 239_700, "Не работат задните кочници",
                    "Сменети задни гарнитури и кочиони цилиндри.")
                    .part("Гарнитури за барабан (комплет)", "1").part("Кочионен цилиндар", "2"),
            visit("SK 6309 BL", 166, ADMIN, 176_400, "Редовен сервис", "Сменето масло и филтри.")
                    .part(OIL, "6.5").part(OIL_FILTER, "1").part(FUEL_FILTER, "1"),
            longVisit("SK 6309 BL", 48, 45, STEFAN, 184_900, "Протекува антифриз", "Сменет ладилник.")
                    .part("Ладилник", "1").part(COOLANT, "8"),
            visit("TE 4122 AD", 126, DEJAN, 219_600, "Се слуша зуење од предното тркало", "Сменет лежај на тркало.")
                    .part("Лежај на тркало", "1"),
            visit("ST 1450 AD", 93, STEFAN, 197_800, "Троши масло", "Сменети гумички на вентилите.")
                    .part("Гумички за вентили (комплет)", "1").part(OIL, "3.3"),
            visit("SK 1001 AA", 232, MARKO, 266_100, "Редовен сервис", "Сменето масло и филтри.")
                    .part(OIL, "6.5").part(OIL_FILTER, "1").part(AIR_FILTER, "1"),
            visit("SK 1001 AA", 26, DEJAN, 277_500, "Замена на гуми",
                    "Поставени четири гуми, балансирани тркала. Проверени кочници.").booked(26, "08:30"),
            visit("M-JA 4521", 122, MARKO, 143_000, "Проверка пред пат за Минхен",
                    "Проверени кочници, течности и гуми. Долеано масло.")
                    .part(OIL, "0.5"),
            visit("SK 2754 AR", 241, STEFAN, 77_900, "Редовен сервис", "Сменето масло и филтри.")
                    .doneFor("076 552 873")
                    .part(OIL, "3").part(OIL_FILTER, "1"),
            visit("SK 2754 AR", 41, MARKO, 86_200, "Преглед по купување на возилото",
                    "Прегледано возило. Сменети предни плочки.").booked(41, "09:00")
                    .part(FRONT_PADS, "1"),
            visit("BT 5555 CD", 198, DEJAN, 244_600, "Не се заклучува", "Сменета брава на возачката врата.")
                    .part("Брава", "1"),

            // The other cancelled ones
            new DemoWorkOrder("SK 1048 CF", 66, "09:30", "Гребнатина на задниот браник")
                    .notes("Клиентот се премисли.")
                    .cancelled(66, "13:15"),
            new DemoWorkOrder("SK 9265 BM", 36, "08:20", "Не работи уредот на плин").mechanic(STEFAN)
                    .started(36, "09:00").mileage(173_200).waiting(36, "10:30")
                    .notes("Делот е прескап за клиентот, возилото е подигнато без поправка.")
                    .cancelled(32, "12:00"),

            // Waiting for parts
            new DemoWorkOrder("SK 5106 AL", 6, "08:15", "Пролизгува куплунгот").booked(6, "08:00").mechanic(DEJAN)
                    .started(6, "09:00").mileage(89_700).waiting(6, "11:40")
                    .notes("Ламелата е нарачана од Крагуевац, стигнува за една недела."),
            new DemoWorkOrder("OH 2305 AE", 4, "10:05", "Не вклучува погон на четири тркала")
                    .booked(4, "10:00").mechanic(MARKO)
                    .started(3, "08:30").mileage(262_900).waiting(3, "12:15")
                    .notes("Нарачан актуатор."),
            new DemoWorkOrder("TE 3380 AC", 3, "09:20", "Тешко менува брзини").booked(2, "09:00").mechanic(ADMIN)
                    .started(3, "10:00").mileage(341_600).waiting(2, "09:45"),
            new DemoWorkOrder("SK 5520 BK", 2, "13:30", "Пукнато предно светло по удар").mechanic(STEFAN)
                    .started(2, "14:10").mileage(61_300).waiting(1, "08:50")
                    .notes("Светлото го носи осигурувањето."),

            // In progress
            new DemoWorkOrder("SK 3388 AT", 2, "08:35", "Чука напред лево при кочење")
                    .booked(2, "08:30").mechanic(MARKO)
                    .started(1, "08:20").mileage(181_200)
                    .workDone("Расклопена предна оска, сменета лева спона.")
                    .part("Спона", "1"),
            new DemoWorkOrder("SK 8840 AP", 1, "09:15", "Замена на предни плочки").booked(1, "09:00").mechanic(MARKO)
                    .started(1, "14:00"),
            new DemoWorkOrder("SK 6025 BT", 1, "08:25", "Се гаси во место").mechanic(STEFAN)
                    .started(1, "09:30").mileage(83_450)
                    .notes("Дијагностиката покажува сензор за проток на воздух."),
            new DemoWorkOrder("KU 1922 AB", 2, "11:10", "Протекува дизел под моторот").mechanic(STEFAN)
                    .started(1, "11:00").mileage(204_700)
                    .workDone("Сменето црево за поврат на гориво.")
                    .part("Црево за гориво (метри)", "1.5"),
            new DemoWorkOrder("SK 5381 AJ", 1, "10:30", "Редовен сервис на 150.000 km")
                    .booked(1, "10:30").mechanic(DEJAN)
                    .started(0, "08:10").mileage(149_850)
                    .part(OIL, "5.5").part(OIL_FILTER, "1"),
            new DemoWorkOrder("ST 2210 AB", 1, "12:45", "Не се затвора лизгачката врата").mechanic(ADMIN)
                    .started(1, "15:20"),

            // Open
            new DemoWorkOrder("TE 2715 AE", 1, "15:30", "Не се отвора задната лева врата"),
            new DemoWorkOrder("SK 3172 AH", 1, "14:10", "Редовен сервис. Клиентката вели дека на студено се слуша "
                    + "металичен звук од десната страна на моторот, кој се губи по неколку минути возење. Да се "
                    + "проверат и кочниците, бидејќи одат на подолг пат следната недела.").booked(1, "14:00"),
            new DemoWorkOrder("OH 1180 AB", 1, "16:00", "Светка лампичката за моторот").mechanic(STEFAN),
            new DemoWorkOrder("SK 7710 BN", 0, "08:05", "Чука напред лево при кочење"),
            new DemoWorkOrder("SK 2049 CN", 0, "08:20", "Редовен сервис на 110.000 km")
                    .booked(0, "08:30").mechanic(MARKO),
            new DemoWorkOrder("SK 4410 CE", 0, "08:40", "Губи антифриз, мора да се долева секоја недела"),
            new DemoWorkOrder("SK 1414 AS", 0, "09:10", "Климата не лади").booked(0, "09:00").mechanic(ADMIN),

            // Completed today
            new DemoWorkOrder("OH 4417 AC", 2, "09:40", "Не пали").mechanic(STEFAN)
                    .started(1, "10:10").mileage(212_350)
                    .workDone("Сменета пумпа за гориво.")
                    .part("Пумпа за гориво", "1")
                    .completed(0, "08:15"),
            new DemoWorkOrder("SK 1975 CA", 1, "11:20", "Редовен сервис и проверка на кочници")
                    .booked(1, "11:00").mechanic(MARKO)
                    .started(1, "13:00").mileage(48_900)
                    .workDone("Сменето масло и филтри. Кочниците се во ред.")
                    .part(OIL, "3.6").part(OIL_FILTER, "1")
                    .completed(0, "08:30"),
            new DemoWorkOrder("SK 2290 AN", 3, "08:50", "Чкрипат задните кочници").booked(3, "08:30").mechanic(DEJAN)
                    .started(3, "09:30").mileage(96_100).waiting(3, "10:15").partsArrived(1, "14:30")
                    .workDone("Сменети задни плочки и дискови.")
                    .part(REAR_PADS, "1").part("Задни дискови", "2")
                    .completed(0, "08:55"),

            // Bookings that ended before the car came, in past weeks and in the days before today
            booking("ST 1450 AD", 40, "09:00", "Редовен сервис").noShow("16:10"),
            booking("SK 8150 AE", 31, "08:30", "Замена на зимски гуми").mechanic(DEJAN).noShow("15:45"),
            booking("TE 4122 AD", 22, "10:00", "Не работи климата").cancelled(23, "12:20"),
            booking("SK 7408 AV", 13, "08:00", "Проверка на кочници").mechanic(MARKO).noShow("16:30"),
            booking("SK 1048 CF", 5, "11:00", "Поправка на задниот браник").mechanic(STEFAN).cancelled(6, "09:40"),
            booking("SK 9032 AK", 4, "13:00", "Не работи централното заклучување").noShow("16:15"),
            booking("SK 2754 AR", 2, "12:30", "Редовен сервис").mechanic(MARKO).cancelled(2, "08:05"),

            // Yesterday's booking that nobody has marked yet
            booking("SK 6309 BL", 1, "15:00", "Проверка пред регистрација").mechanic(MARKO),

            // Today, next to the two cars that have arrived
            booking("ST 1450 AD", 0, "08:00", "Редовен сервис").mechanic(DEJAN).noShow("09:05"),
            booking("BT 1087 AC", 0, "10:00", "Чука напред десно").mechanic(STEFAN).cancelled(0, "08:25"),
            booking("SK 8150 AE", 0, "13:30", "Замена на зимски гуми").mechanic(MARKO),
            booking("SK 9265 BM", 0, "14:30", "Не работи уредот на плин"),

            // The next two weeks, and one further ahead
            booking("SK 4821 BV", -1, "08:30", "Редовен сервис").mechanic(MARKO),
            booking("SK 9032 AK", -1, "08:30", "Не работи централното заклучување"),
            booking("TE 4122 AD", -1, "11:00", "Не работи климата").mechanic(DEJAN),
            booking("SK 1048 CF", -2, "09:00", "Поправка на задниот браник").mechanic(STEFAN),
            booking("SK 7408 AV", -2, "13:00", "Проверка на кочници"),
            booking("BT 3412 AB", -3, "08:00", "Замена на предни плочки").mechanic(MARKO),
            booking("SK 6642 BD", -3, "10:00", "Тешко пали наутро"),
            booking("SK 5520 BK", -3, "14:30", "Редовен сервис на 60.000 km").mechanic(ADMIN),
            booking("SK 2754 AR", -4, "09:30", "Редовен сервис").mechanic(STEFAN),
            booking("OH 4417 AC", -4, "12:00", "Проверка на акумулатор и алтернатор"),
            booking("SK 9981 BA", -5, "08:30", "Замена на задни плочки").mechanic(DEJAN),
            booking("SK 1001 AA", -5, "09:00", "Замена на ремен за развод").mechanic(MARKO),
            booking("ST 1450 AD", -5, "10:30", "Редовен сервис"),
            booking("SK 9265 BM", -6, "08:00", "Пишти ременот при палење").mechanic(STEFAN),
            booking("M-JA 4521", -6, "11:00", "Проверка пред пат за Минхен").mechanic(MARKO),
            booking("SK 1599 CK", -7, "09:00", "Чука одзади на нерамен пат"),
            booking("SK 1048 CF", -7, "10:00", "Замена на зимски гуми"),
            booking("BT 1087 AC", -7, "13:30", "Редовен сервис").mechanic(DEJAN),
            booking("TE 3380 AC", -8, "08:30", "Редовен сервис. Да се проверат и кочниците."),
            booking("SK 8840 AP", -8, "10:00", "Замена на зимски гуми").mechanic(MARKO),
            booking("SK 1975 CA", -9, "09:00", "Губи притисок предната десна гума"),
            booking("SK 2290 AN", -9, "09:00", "Замена на предни плочки").mechanic(STEFAN),
            booking("SK 6025 BT", -10, "11:00", "Редовен сервис").mechanic(STEFAN),
            booking("SK 7710 BN", -11, "08:30", "Не работи греењето на седиштата"),
            booking("SK 3388 AT", -11, "12:30", "Проверка на трап по поправката").mechanic(MARKO),
            booking("SK 1599 CK", -20, "09:00", "Редовен сервис на 90.000 km").mechanic(MARKO));

    private DemoWorkOrders() {
    }

    /** A completed visit that took one day. The hours vary a little from day to day. */
    private static DemoWorkOrder visit(String plate, int workingDaysAgo, String mechanic, int mileage, String reason,
                                       String workDone) {
        return new DemoWorkOrder(plate, workingDaysAgo, "08:%02d".formatted(workingDaysAgo % 6 * 10), reason)
                .mechanic(mechanic)
                .started(workingDaysAgo, "09:%02d".formatted(workingDaysAgo % 12 * 5))
                .mileage(mileage)
                .workDone(workDone)
                .completed(workingDaysAgo, "%d:%02d".formatted(11 + workingDaysAgo % 5, workingDaysAgo % 4 * 15));
    }

    /** A completed visit that waited for parts until the day it was completed. */
    private static DemoWorkOrder longVisit(String plate, int workingDaysAgo, int completedDaysAgo, String mechanic,
                                           int mileage, String reason, String workDone) {
        return new DemoWorkOrder(plate, workingDaysAgo, "08:30", reason)
                .mechanic(mechanic)
                .started(workingDaysAgo, "09:15")
                .mileage(mileage)
                .waiting(workingDaysAgo, "11:30")
                .partsArrived(completedDaysAgo, "09:40")
                .workDone(workDone)
                .completed(completedDaysAgo, "14:20");
    }
}
