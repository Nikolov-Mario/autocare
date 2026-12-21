package mk.ukim.finki.autocare.bootstrap;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.enumerations.FuelType;
import mk.ukim.finki.autocare.model.validation.PhoneRules;
import mk.ukim.finki.autocare.model.validation.PlateRules;
import mk.ukim.finki.autocare.model.validation.VinRules;

import java.util.List;
import java.util.Map;

import static mk.ukim.finki.autocare.model.enumerations.FuelType.DIESEL;
import static mk.ukim.finki.autocare.model.enumerations.FuelType.ELECTRIC;
import static mk.ukim.finki.autocare.model.enumerations.FuelType.HYBRID;
import static mk.ukim.finki.autocare.model.enumerations.FuelType.LPG;
import static mk.ukim.finki.autocare.model.enumerations.FuelType.PETROL;

/**
 * The demo vehicles that the {@code dev} profile adds to an empty database, with the demo customers: 55, from
 * Skopje, Bitola, Kumanovo, Ohrid, Štip and Tetovo, years 1998 to 2026, about two thirds with a VIN.
 * Each one names its owner by phone, as written in {@link DemoCustomers}. The review checklist relies on some:
 * <ul>
 *   <li>SK 1234 AB, Volkswagen Golf 2015, owned by Ана Петровска</li>
 *   <li>BT 5555 CD, inactive, owned by Игор Стојанов, who is inactive too</li>
 *   <li>Зоран Димовски's 4 company cars</li>
 *   <li>Методија Јанев's BMW with the German plate M-JA 4521</li>
 * </ul>
 * Four customers own no vehicle. Илија Најдовски, Мирослав Ангелов and Огнен Костов can be deleted; Чедомир Пешевски
 * can't, because one of the {@link DemoWorkOrders} was done for that customer. No vehicle uses Alfa Romeo, Jeep, Land Rover, Lexus or Porsche. No demo vehicle has
 * SK 777 XY, which the checklist creates.
 */
final class DemoVehicles {

    record DemoVehicle(String plate, String make, String model, int year, String vin, FuelType fuelType,
                       String ownerPhone, String notes, boolean active) {

        /**
         * The plate and VIN are stored as the form stores them, so a demo vehicle that breaks a rule fails the
         * startup instead of being saved.
         */
        Vehicle toVehicle(Map<String, Make> makesByName, Map<String, Customer> customersByPhone) {
            Make make = find(makesByName, this.make, "make");
            Customer owner = find(customersByPhone, PhoneRules.normalize(this.ownerPhone), "owner");
            String storedPlate = PlateRules.normalize(this.plate);
            Vehicle vehicle = new Vehicle(storedPlate, PlateRules.key(storedPlate), make, this.model, this.year, owner);
            vehicle.setVin(VinRules.normalize(this.vin));
            vehicle.setFuelType(this.fuelType);
            vehicle.setNotes(this.notes);
            vehicle.setActive(this.active);
            return vehicle;
        }

        private <T> T find(Map<String, T> byKey, String key, String what) {
            T found = byKey.get(key);
            if (found == null) {
                throw new IllegalStateException("Demo vehicle " + this.plate + ": no " + what + " " + key);
            }
            return found;
        }
    }

    static final List<DemoVehicle> ALL = List.of(
            vehicle("SK 1234 AB", "Volkswagen", "Golf", 2015, "WVWZZZAUZFW123456", PETROL, "070 123 456"),
            new DemoVehicle("BT 5555 CD", "Opel", "Astra", 2006, "W0L0AHL4865012345", DIESEL, "071 555 444",
                    "Не е во употреба откако сопственикот се пресели.", false),

            // Зоран Димовски: the company's cars
            new DemoVehicle("KU 2201 AD", "Volkswagen", "Transporter", 2017, "WV1ZZZ7HZHH123456", DIESEL,
                    "070 400 300", "Комбе на фирмата.", true),
            vehicle("KU 2202 AD", "Škoda", "Octavia Combi", 2019, "TMBJJ7NE5K0234567", DIESEL, "070 400 300"),
            vehicle("KU 3150 BE", "Ford", "Transit", 2014, "WF0XXXTTGXEY23456", DIESEL, "070 400 300"),
            new DemoVehicle("KU 4471 AC", "Dacia", "Dokker", 2018, null, LPG, "070 400 300",
                    "Фабрички вграден плин.", true),

            new DemoVehicle("M-JA 4521", "BMW", "320d", 2018, "WBA8E9C50JK123456", DIESEL, "+49 151 23456789",
                    "Германски таблички.", true),
            vehicle("SK 4821 BV", "Toyota", "Yaris Hybrid", 2020, "VNKKD3D300A123456", HYBRID, "075 218 334"),
            vehicle("SK 9032 AK", "Renault", "Clio", 2011, null, PETROL, "075 218 334"),
            vehicle("SK 7710 BN", "Kia", "Ceed", 2019, "U5YH5819AKL123456", PETROL, "072 341 905"),
            vehicle("SK 3388 AT", "Audi", "A4 Avant", 2017, "WAUZZZF4XHA123456", DIESEL, "078 662 110"),
            vehicle("SK 2049 CN", "Mini", "Cooper", 2013, null, PETROL, "078 662 110"),
            new DemoVehicle("SK 5106 AL", "Zastava", "Yugo Koral 55", 1998, null, PETROL, "02 3123 456",
                    "Старо возило, деловите се нарачуваат.", true),
            vehicle("SK 6642 BD", "Peugeot", "308", 2016, "VF3LBBHZHGS123456", DIESEL, "070 887 223"),
            vehicle("SK 1975 CA", "Hyundai", "i20", 2021, "NLHBN51GAMZ123456", PETROL, "076 450 981"),
            vehicle("SK 8150 AE", "Volkswagen", "Passat", 2009, "WVWZZZ3CZ9E123456", DIESEL, "077 312 640"),
            vehicle("SK 3307 BC", "Fiat", "Punto", 2004, null, PETROL, "077 312 640"),
            vehicle("SK 2290 AN", "Citroën", "C3", 2018, "VF7SXHMZ6JT123456", PETROL, "071 903 452"),
            vehicle("BT 3412 AB", "Škoda", "Fabia", 2012, "TMBEC25J2C3123456", PETROL, "047 223 456"),
            vehicle("BT 1087 AC", "Mercedes-Benz", "C 220", 2008, "WDD2040081F123456", DIESEL, "047 223 456"),
            new DemoVehicle("SK 4410 CE", "Opel", "Corsa", 2010, null, LPG, "070 515 717",
                    "Вграден плин.", true),
            vehicle("SK 9981 BA", "Mazda", "CX-5", 2022, "JMZKF6W1A00123456", PETROL, "078 224 391"),
            vehicle("ST 2210 AB", "Volkswagen", "Caddy", 2016, "WV1ZZZ2KZGX123456", DIESEL, "032 384 210"),
            vehicle("ST 1450 AD", "Dacia", "Logan", 2008, null, LPG, "032 384 210"),
            vehicle("SK 3172 AH", "Suzuki", "Swift", 2014, null, PETROL, "075 610 238"),
            vehicle("SK 6025 BT", "Nissan", "Qashqai", 2019, "SJNFAAJ11U2123456", PETROL, "076 118 905"),
            vehicle("SK 7408 AV", "Ford", "Focus", 2007, null, DIESEL, "072 774 126"),
            vehicle("SK 1599 CK", "Honda", "Civic", 2018, "SHHFK7760JU123456", PETROL, "070 246 813"),
            vehicle("OH 1180 AB", "Volkswagen", "Polo", 2013, "WVWZZZ6RZDY123456", PETROL, "046 261 774"),
            vehicle("OH 2305 AE", "Mitsubishi", "L200", 2011, null, DIESEL, "046 261 774"),
            vehicle("SK 8840 AP", "Renault", "Megane", 2016, "VF1RFB00X56234567", DIESEL, "077 453 129"),
            vehicle("OH 4417 AC", "Peugeot", "206", 2003, null, PETROL, "071 338 760"),
            vehicle("SK 5520 BK", "Volvo", "XC60", 2020, "YV1UZA8VDL1123456", HYBRID, "078 905 412"),
            vehicle("SK 3061 CD", "Hyundai", "Tucson", 2023, "TMAJ3814AP1123456", HYBRID, "070 662 905"),
            vehicle("SK 1414 AS", "Seat", "Leon", 2017, "VSSZZZ5FZHR123456", DIESEL, "075 873 214"),
            vehicle("SK 9265 BM", "Chevrolet", "Aveo", 2009, null, LPG, "075 873 214"),
            vehicle("KU 1922 AB", "Opel", "Insignia", 2015, "W0LGT8EN6F1123456", DIESEL, "031 425 680"),
            vehicle("SK 4703 CC", "Fiat", "Doblo", 2012, null, null, "076 334 109"),
            vehicle("OH 3390 AD", "Volkswagen", "Golf", 2005, null, DIESEL, "072 509 663"),
            vehicle("SK 8102 BE", "Toyota", "Corolla", 2021, "SB1Z93BE10E123456", HYBRID, "070 338 521"),
            vehicle("SK 2754 AR", "Kia", "Picanto", 2016, null, PETROL, "071 662 487"),
            vehicle("SK 6309 BL", "BMW", "X3", 2014, "WBAWY310X0L123456", DIESEL, "078 117 349"),
            vehicle("SK 1048 CF", "Volkswagen", "Tiguan", 2020, "WVGZZZ5NZLW123456", PETROL, "078 117 349"),
            vehicle("ST 3045 AC", "Renault", "Captur", 2019, "VF1RJB00062123456", PETROL, "075 990 412"),
            vehicle("SK 7007 EV", "Tesla", "Model 3", 2023, "LRW3E7EK0PC123456", ELECTRIC, "077 801 236"),
            vehicle("SK 5381 AJ", "Škoda", "Superb", 2018, "TMBJH7NP8J7123456", DIESEL, "070 778 104"),
            vehicle("TE 1205 AB", "Opel", "Zafira", 2004, null, DIESEL, "044 335 218"),
            vehicle("TE 3380 AC", "Mercedes-Benz", "Sprinter", 2016, "WDB9066331S123456", DIESEL, "070 641 359"),
            vehicle("TE 4122 AD", "Audi", "A6", 2012, "WAUZZZ4G1CN123456", DIESEL, "070 641 359"),
            vehicle("TE 2715 AE", "Volkswagen", "Passat", 2002, null, DIESEL, "071 204 667"),
            vehicle("SK 7593 BF", "Dacia", "Duster", 2022, "UU1HSDAG568123456", LPG, "072 685 340"),
            vehicle("SK 3926 CA", "Nissan", "Leaf", 2020, "SJNFAAZE1U0123456", ELECTRIC, "078 349 552"),

            // Петар Шекеринов: the family's three cars
            vehicle("SK 1001 AA", "Mercedes-Benz", "E 220", 2010, "WDD2120021A123456", DIESEL, "02 3216 788"),
            new DemoVehicle("SK 6688 BB", "Ford", "Puma", 2026, "WF02XXERK2TA12345", HYBRID, "02 3216 788",
                    "Ново возило, прв сервис по 15.000 km.", true),
            vehicle("SK 2470 CB", "Citroën", "Berlingo", 2006, null, null, "02 3216 788"));

    private DemoVehicles() {
    }

    private static DemoVehicle vehicle(String plate, String make, String model, int year, String vin,
                                       FuelType fuelType, String ownerPhone) {
        return new DemoVehicle(plate, make, model, year, vin, fuelType, ownerPhone, null, true);
    }
}
