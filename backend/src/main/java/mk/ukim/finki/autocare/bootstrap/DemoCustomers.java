package mk.ukim.finki.autocare.bootstrap;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.validation.PhoneRules;

import java.util.List;

/**
 * The demo customers that the {@code dev} profile adds to an empty database: 45, so the list has 3 pages.
 * The review checklist relies on some of them:
 * <ul>
 *   <li>Ана Петровска, 070 123 456</li>
 *   <li>Игор Стојанов, 071 555 444, inactive</li>
 *   <li>Методија Јанев, with a German +49 number</li>
 *   <li>Зоран Димовски, the contact person for a small company's cars</li>
 * </ul>
 * Their vehicles are added with the vehicles. No demo customer has 070 999 888, which the checklist creates.
 */
final class DemoCustomers {

    record DemoCustomer(String firstName, String lastName, String phone, String email, String address,
                        String notes, boolean active) {

        /** The phone is written here as people type it and stored normalised, like in the form. */
        Customer toCustomer() {
            Customer customer = new Customer(this.firstName, this.lastName, PhoneRules.normalize(this.phone));
            customer.setEmail(this.email);
            customer.setAddress(this.address);
            customer.setNotes(this.notes);
            customer.setActive(this.active);
            return customer;
        }
    }

    static final List<DemoCustomer> ALL = List.of(
            active("Ана", "Петровска", "070 123 456", "ana.petrovska@gmail.com", "ул. Партизанска 12, Скопје", null),
            new DemoCustomer("Игор", "Стојанов", "071 555 444", null, "ул. Илинденска 45, Битола",
                    "Се пресели во Германија.", false),
            active("Зоран", "Димовски", "070 400 300", "zoran@dimovski-transport.mk", "ул. Индустриска 8, Куманово",
                    "Контакт лице за возилата на фирмата Димовски Транспорт ДООЕЛ."),
            active("Методија", "Јанев", "+49 151 23456789", "metodija.janev@gmx.de", null,
                    "Живее во Минхен, доаѓа во летниот период."),
            active("Весна", "Петровска", "075 218 334", null, "бул. Јане Сандански 76, Скопје", null),
            active("Марија", "Андонова", "072 341 905", "marija.andonova@yahoo.com", null, null),
            active("Александар", "Трајков", "078 662 110", null, null, null),
            active("Благој", "Ристовски", "02 3123 456", null, "ул. Даме Груев 3, Скопје", null),
            active("Бојан", "Илиески", "070 887 223", null, null, null),
            active("Валентина", "Николовска", "076 450 981", "valentina.n@outlook.com", null, null),
            active("Глигор", "Велјановски", "077 312 640", null, null, null),
            active("Даниела", "Костовска", "071 903 452", null, "ул. Пиринска 22, Скопје", null),
            active("Дарко", "Спасовски", "047 223 456", null, "ул. Широк Сокак 20, Битола", null),
            active("Ѓорѓи", "Јованоски", "070 515 717", null, null, null),
            active("Елена", "Митреска", "078 224 391", "elena.mitreska@gmail.com", null, null),
            active("Живко", "Тасевски", "032 384 210", null, "ул. Ванчо Прке 15, Штип", null),
            active("Зорица", "Атанасова", "075 610 238", null, null, null),
            active("Ивана", "Стефановска", "076 118 905", "ivana.stefanovska@gmail.com", null, null),
            active("Јован", "Арсовски", "072 774 126", null, null, null),
            active("Катерина", "Ангеловска", "070 246 813", null, null, "Претпочита повик, не порака."),
            active("Кире", "Наумовски", "046 261 774", null, "ул. Македонски Просветители 30, Охрид", null),
            active("Лидија", "Димитрова", "077 453 129", null, null, null),
            active("Љупчо", "Попоски", "071 338 760", null, "Охрид", null),
            active("Методи", "Ристески", "078 905 412", null, null, null),
            active("Наташа", "Велковска", "070 662 905", "natasa.velkovska@yahoo.com", null, null),
            active("Небојша", "Јакимовски", "075 873 214", null, null, null),
            active("Оливер", "Здравковски", "031 425 680", null, "ул. Октомвриска Револуција 9, Куманово", null),
            active("Павле", "Стоименов", "076 334 109", null, null, null),
            active("Ристо", "Талевски", "072 509 663", null, "Струга", null),
            active("Сашо", "Мицевски", "070 338 521", null, null, null),
            active("Снежана", "Трајановска", "071 662 487", "snezana.t@gmail.com", null, null),
            active("Тони", "Ѓоргиевски", "078 117 349", null, null, null),
            active("Тамара", "Костадинова", "075 990 412", null, "ул. Гоце Делчев 5, Штип", null),
            active("Филип", "Цветковски", "077 801 236", "filip.cvetkovski@gmail.com", null, null),
            active("Христина", "Јовановска", "070 778 104", null, null, null),
            active("Цветанка", "Ничевска", "044 335 218", null, "ул. Илинденска 101, Тетово", null),
            active("Арбен", "Шабани", "070 641 359", null, "Тетово", null),
            active("Чедомир", "Пешевски", "076 552 873", null, null, null),
            active("Бесим", "Алији", "071 204 667", null, "Гостивар", null),
            active("Драган", "Миленковски", "072 685 340", null, null, null),
            active("Емилија", "Стојковска", "078 349 552", "emilija.stojkovska@outlook.com", null, null),
            active("Илија", "Најдовски", "075 461 108", null, null, null),
            active("Мирослав", "Ангелов", "077 226 590", null, null, null),
            active("Огнен", "Костов", "070 935 126", null, null, null),
            active("Петар", "Шекеринов", "02 3216 788", null, "ул. Мито Хаџивасилев 14, Скопје",
                    "Возилото најчесто го носи синот."));

    private DemoCustomers() {
    }

    private static DemoCustomer active(String firstName, String lastName, String phone, String email, String address,
                                       String notes) {
        return new DemoCustomer(firstName, lastName, phone, email, address, notes, true);
    }
}
