package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The admin's vehicles API: the list with its search, inactive switch, order and paging; add and edit with the
 * plate, VIN, model and year rules; duplicates; active owners only; change of owner; delete and deactivate.
 * <p>
 * Phones in this class start with 076; plates start with V, apart from SK 777 XY, SK 2468 VB, BT 5656 CD and
 * KU 3456 TE.
 */
class VehicleApiTest extends RecordsApiTestSupport {

    private static final String PLATE_FORM =
            "Табличката може да има само латински букви, цифри, празни места и цртички, на пр. SK 1234 AB.";
    private static final String VIN_FORM =
            "Бројот на шасија има точно 17 латински букви и цифри, без I, O и Q, на пр. WVWZZZ1KZFW123456.";

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void add_savesThePlateVinAndModelTidied_withItsOwner() throws Exception {
        Customer owner = customer("Елена", "Додевска", "076 100 001");

        addVehicle(owner, "sk  777-xy", "Volkswagen", "  Golf   Variant ", 2015, " wvw zzz 1kz fw777001 ", "DIESEL",
                " Нова гума ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.plate").value("SK 777-XY"))
                .andExpect(jsonPath("$.makeId").value(make("Volkswagen").getId()))
                .andExpect(jsonPath("$.make").value("Volkswagen"))
                .andExpect(jsonPath("$.model").value("Golf Variant"))
                .andExpect(jsonPath("$.year").value(2015))
                .andExpect(jsonPath("$.vin").value("WVWZZZ1KZFW777001"))
                .andExpect(jsonPath("$.fuelType").value("DIESEL"))
                .andExpect(jsonPath("$.notes").value("Нова гума"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.owner.id").value(owner.getId()))
                .andExpect(jsonPath("$.owner.firstName").value("Елена"))
                .andExpect(jsonPath("$.owner.lastName").value("Додевска"))
                .andExpect(jsonPath("$.owner.phone").value("+38976100001"))
                .andExpect(jsonPath("$.owner.active").value(true));
    }

    @Test
    void add_withAPlateAnotherVehicleHas_writtenDifferently_isRefused_namingItAndItsOwner() throws Exception {
        Customer owner = customer("Елена", "Додевска", "076 100 001");
        Vehicle existing = vehicle("SK 2468 VB", "Volkswagen", "Golf", 2015, owner);

        addVehicle(owner, "sk-2468-vb", "Opel", "Astra", 2010, null, null, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLATE_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.fieldErrors.plate")
                        .value("Возилото SK 2468 VB (Volkswagen Golf, Елена Додевска) веќе ја има оваа табличка."))
                .andExpect(jsonPath("$.details.vehicleId").value(existing.getId()))
                .andExpect(jsonPath("$.details.plate").value("SK 2468 VB"))
                .andExpect(jsonPath("$.details.inactive").value(false));
    }

    @Test
    void add_withThePlateOfAnInactiveVehicle_isRefused_withItsIdAndInactive() throws Exception {
        Customer igor = inactiveCustomer("Игор", "Стојанов", "076 110 001");
        Vehicle existing = inactiveVehicle("BT 5656 CD", "Opel", "Astra", 2006, igor);
        Customer buyer = customer("Нов", "Купувач", "076 110 002");

        addVehicle(buyer, "bt-5656-cd", "Opel", "Astra", 2006, null, null, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLATE_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.message").value("Неактивното возило BT 5656 CD (Opel Astra, Игор Стојанов) "
                        + "веќе ја има оваа табличка. Можете повторно да го активирате."))
                .andExpect(jsonPath("$.details.vehicleId").value(existing.getId()))
                .andExpect(jsonPath("$.details.inactive").value(true));
    }

    @Test
    void add_withAVinAnotherVehicleHas_isRefused_inactiveOnesIncluded() throws Exception {
        Customer owner = customer("Петар", "Шасиски", "076 120 001");
        Vehicle active = vehicle("VVN 1", "Volkswagen", "Passat", 2016, "TMBJJ7NE8F0123456", owner, true);
        Vehicle inactive = vehicle("VVN 3", "Ford", "Focus", 2009, "WF0AXXGCDA1234567", owner, false);

        addVehicle(owner, "VVN 2", "Volkswagen", "Passat", 2016, "tmb jj7 ne8f0123456", null, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VIN_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.fieldErrors.vin")
                        .value("Возилото VVN 1 (Volkswagen Passat, Петар Шасиски) веќе го има овој број на шасија."))
                .andExpect(jsonPath("$.details.vehicleId").value(active.getId()))
                .andExpect(jsonPath("$.details.inactive").value(false));
        addVehicle(owner, "VVN 2", "Ford", "Focus", 2009, "WF0AXXGCDA1234567", null, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.details.vehicleId").value(inactive.getId()))
                .andExpect(jsonPath("$.details.inactive").value(true));
    }

    @Test
    void manyVehicles_withoutAVin_areAllowed() throws Exception {
        Customer owner = customer("Без", "Шасија", "076 130 001");

        for (String plate : new String[]{"VNV 1", "VNV 2", "VNV 3"}) {
            String noVin = plate.endsWith("1") ? null : plate.endsWith("2") ? "" : "   ";
            addVehicle(owner, plate, "Fiat", "Punto", 2005, noVin, null, null)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.vin").isEmpty());
        }
    }

    @Test
    void add_withAPlateThatBreaksTheRule_isRefused_showingTheExpectedForm() throws Exception {
        Customer owner = customer("Правило", "Табличка", "076 140 001");

        for (String plate : new String[]{"СК 777 ХУ", "SK 777 ХУ", "- -", "SK.777", "SK_777"}) {
            addVehicle(owner, plate, "Fiat", "Punto", 2005, null, null, null)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.fieldErrors.plate").value(PLATE_FORM));
        }
        addVehicle(owner, "SK 1234 ABCDEFGH", "Fiat", "Punto", 2005, null, null, null)
                .andExpect(jsonPath("$.fieldErrors.plate").value("Табличката може да има најмногу 15 знаци."));
        addVehicle(owner, " ", "Fiat", "Punto", 2005, null, null, null)
                .andExpect(jsonPath("$.fieldErrors.plate").value("Внесете регистарска табличка."));
    }

    @Test
    void add_withAVinThatBreaksTheRule_isRefused_showingTheExpectedForm() throws Exception {
        Customer owner = customer("Правило", "Шасија", "076 150 001");

        for (String vin : new String[]{"WVWZZZ1KZFW12345O", "WVWZZZ1KZFW12345I", "WVWZZZ1KZFW12345Q",
                "WVWZZZ1KZFW12345", "WVWZZZ1KZFW1234567", "WVWZZZ1KZ-W123456"}) {
            addVehicle(owner, "VRV 1", "Fiat", "Punto", 2005, vin, null, null)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.vin").value(VIN_FORM));
        }
    }

    @Test
    void add_withAModelOver50Characters_orWithoutOne_isRefused() throws Exception {
        Customer owner = customer("Правило", "Модел", "076 160 001");

        addVehicle(owner, "VMD 1", "Fiat", "M".repeat(51), 2005, null, null, null)
                .andExpect(jsonPath("$.fieldErrors.model").value("Моделот може да има најмногу 50 знаци."));
        addVehicle(owner, "VMD 1", "Fiat", " " + "M".repeat(50), 2005, null, null, null)
                .andExpect(jsonPath("$.fieldErrors.model").value("Моделот може да има најмногу 50 знаци."));
        addVehicle(owner, "VMD 1", "Fiat", "  ", 2005, null, null, null)
                .andExpect(jsonPath("$.fieldErrors.model").value("Внесете модел."));
        addVehicle(owner, "VMD 1", "Fiat", "M".repeat(50), 2005, null, null, null)
                .andExpect(status().isOk());
    }

    @Test
    void add_withoutOwnerMakeOrYear_orWithLongNotes_isRefused() throws Exception {
        this.mockMvc.perform(withJson(post("/api/vehicles/add"), json("plate", "VMS 1", "model", "Punto",
                        "notes", "Н".repeat(2001))).session(this.admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.ownerId").value("Изберете сопственик."))
                .andExpect(jsonPath("$.fieldErrors.makeId").value("Изберете марка."))
                .andExpect(jsonPath("$.fieldErrors.year").value("Внесете година на производство."))
                .andExpect(jsonPath("$.fieldErrors.notes").value("Забелешките може да имаат најмногу 2000 знаци."));
    }

    @Test
    void year_from1950ToNextYear_isAccepted() throws Exception {
        Customer owner = customer("Правило", "Година", "076 170 001");

        addVehicle(owner, "VYR 1950", "Fiat", "1100", 1950, null, null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(1950));
        addVehicle(owner, "VYR 2", "Tesla", "Model Y", nextYear(), null, "ELECTRIC", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(nextYear()));
    }

    @Test
    void year_before1950_orAfterNextYear_isRefused_withTheLimits() throws Exception {
        Customer owner = customer("Правило", "Година", "076 170 001");

        for (int year : new int[]{1949, nextYear() + 1}) {
            addVehicle(owner, "VYR 3", "Fiat", "Punto", year, null, null, null)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("YEAR_OUT_OF_RANGE"))
                    .andExpect(jsonPath("$.fieldErrors.year")
                            .value("Годината мора да биде од 1950 до %d.".formatted(nextYear())))
                    .andExpect(jsonPath("$.details.min").value(1950))
                    .andExpect(jsonPath("$.details.max").value(nextYear()));
        }
        assertThat(this.vehicleRepository.findByPlateKey("VYR3")).isEmpty();
    }

    @Test
    void theYear_isCheckedOnceTheOtherFieldsAreRight() throws Exception {
        Customer owner = customer("Правило", "Година", "076 170 001");

        addVehicle(owner, "СК 1", "Fiat", "Punto", 1949, null, null, null)
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.plate").value(PLATE_FORM))
                .andExpect(jsonPath("$.fieldErrors.year").doesNotExist());
    }

    @Test
    void add_withAnUnknownFuelType_isAnInvalidRequest() throws Exception {
        Customer owner = customer("Правило", "Гориво", "076 180 001");

        addVehicle(owner, "VFT 1", "Fiat", "Punto", 2005, null, "STEAM", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void add_withAnUnknownMakeOrOwner_isNotFound() throws Exception {
        Customer owner = customer("Правило", "Непознат", "076 190 001");

        this.mockMvc.perform(withJson(post("/api/vehicles/add"), json("ownerId", owner.getId(), "plate", "VUK 1",
                        "makeId", 999999, "model", "Punto", "year", 2005)).session(this.admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MAKE_NOT_FOUND"));
        this.mockMvc.perform(withJson(post("/api/vehicles/add"), json("ownerId", 999999, "plate", "VUK 1",
                        "makeId", make("Fiat").getId(), "model", "Punto", "year", 2005)).session(this.admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"));
    }

    @Test
    void add_forAnInactiveCustomer_isRefused_andSavesNothing() throws Exception {
        Customer igor = inactiveCustomer("Игор", "Неактивен", "076 200 001");

        addVehicle(igor, "VIC 1", "Fiat", "Punto", 2005, null, null, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors.ownerId")
                        .value("Клиентот Игор Неактивен е неактивен. Прво активирајте го повторно."))
                .andExpect(jsonPath("$.details.customerId").value(igor.getId()))
                .andExpect(jsonPath("$.details.name").value("Игор Неактивен"));

        assertThat(this.vehicleRepository.findByPlateKey("VIC1")).isEmpty();
    }

    @Test
    void changeOwner_movesTheVehicle_toTheNewOwnersDetail() throws Exception {
        Customer seller = customer("Стар", "Сопственик", "076 210 001");
        Customer buyer = customer("Нов", "Сопственик", "076 210 002");
        Vehicle car = vehicle("VCO 1", "Opel", "Corsa", 2012, seller);

        changeOwner(car, buyer.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner.id").value(buyer.getId()))
                .andExpect(jsonPath("$.owner.lastName").value("Сопственик"));

        this.mockMvc.perform(get("/api/customers/" + buyer.getId()).session(this.admin))
                .andExpect(jsonPath("$.vehicles[*].plate", contains("VCO 1")));
        this.mockMvc.perform(get("/api/customers/" + seller.getId()).session(this.admin))
                .andExpect(jsonPath("$.vehicles").isEmpty());
    }

    @Test
    void changeOwner_toAnInactiveCustomer_isRefused_andKeepsTheOwner() throws Exception {
        Customer owner = customer("Стар", "Сопственик", "076 220 001");
        Customer inactive = inactiveCustomer("Неактивен", "Купувач", "076 220 002");
        Vehicle car = vehicle("VCO 2", "Opel", "Corsa", 2012, owner);

        changeOwner(car, inactive.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors.ownerId").exists());

        this.mockMvc.perform(get("/api/vehicles/" + car.getId()).session(this.admin))
                .andExpect(jsonPath("$.owner.id").value(owner.getId()));
    }

    @Test
    void changeOwner_toTheCurrentOwner_changesNothing() throws Exception {
        Customer owner = customer("Ист", "Сопственик", "076 230 001");
        Vehicle car = vehicle("VCO 3", "Opel", "Corsa", 2012, owner);

        changeOwner(car, owner.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner.id").value(owner.getId()))
                .andExpect(jsonPath("$.plate").value("VCO 3"));
    }

    @Test
    void changeOwner_ofAnInactiveVehicle_isAllowed() throws Exception {
        Customer seller = customer("Стар", "Сопственик", "076 240 001");
        Customer buyer = customer("Нов", "Сопственик", "076 240 002");
        Vehicle car = inactiveVehicle("VCO 4", "Opel", "Corsa", 2002, seller);

        changeOwner(car, buyer.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner.id").value(buyer.getId()))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void changeOwner_withoutAnOwner_orToAnUnknownOne_isRefused() throws Exception {
        Customer owner = customer("Стар", "Сопственик", "076 250 001");
        Vehicle car = vehicle("VCO 5", "Opel", "Corsa", 2012, owner);

        this.mockMvc.perform(withJson(post("/api/vehicles/" + car.getId() + "/change-owner"), "{}").session(this.admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.ownerId").value("Изберете сопственик."));
        changeOwner(car, 999999L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"));
    }

    @Test
    void edit_changesTheVehiclesOwnFields_butNeverTheOwner() throws Exception {
        Customer owner = customer("Стар", "Сопственик", "076 260 001");
        Customer other = customer("Друг", "Клиент", "076 260 002");
        Vehicle car = vehicle("VED 1", "Volkswagen", "Golf", 2012, owner);

        this.mockMvc.perform(withJson(put("/api/vehicles/edit/" + car.getId()), json("plate", "ved-1", "makeId",
                        make("Volkswagen").getId(), "model", " Polo ", "year", 2018, "vin", "wvwzzz6rzjy260001",
                        "fuelType", "LPG", "notes", "Ново", "ownerId", other.getId())).session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plate").value("VED-1"))
                .andExpect(jsonPath("$.model").value("Polo"))
                .andExpect(jsonPath("$.year").value(2018))
                .andExpect(jsonPath("$.vin").value("WVWZZZ6RZJY260001"))
                .andExpect(jsonPath("$.fuelType").value("LPG"))
                .andExpect(jsonPath("$.notes").value("Ново"))
                .andExpect(jsonPath("$.owner.id").value(owner.getId()));
    }

    @Test
    void edit_keepingItsOwnPlateAndVin_isAllowed() throws Exception {
        Customer owner = customer("Стар", "Сопственик", "076 270 001");
        Vehicle car = vehicle("VED 2", "Volkswagen", "Golf", 2012, "WVWZZZ1KZCW270001", owner, true);

        editVehicle(car, "ved-2", "Golf", 2013, "wvw zzz 1kz cw270001")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plate").value("VED-2"))
                .andExpect(jsonPath("$.year").value(2013));
    }

    @Test
    void edit_refused_leavesTheVehicleUnchanged() throws Exception {
        Customer owner = customer("Стар", "Сопственик", "076 280 001");
        Vehicle car = vehicle("VER 1", "Volkswagen", "Golf", 2012, owner);
        vehicle("VER 2", "Volkswagen", "Polo", 2014, "WVWZZZ6RZEY280002", owner, true);

        editVehicle(car, "VER 2", "Passat", 2015, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLATE_ALREADY_EXISTS"));
        editVehicle(car, "VER 1", "Passat", 2015, "WVWZZZ6RZEY280002")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VIN_ALREADY_EXISTS"));
        editVehicle(car, "VER 9", "Passat", 1949, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("YEAR_OUT_OF_RANGE"));

        this.mockMvc.perform(get("/api/vehicles/" + car.getId()).session(this.admin))
                .andExpect(jsonPath("$.plate").value("VER 1"))
                .andExpect(jsonPath("$.model").value("Golf"))
                .andExpect(jsonPath("$.year").value(2012))
                .andExpect(jsonPath("$.vin").isEmpty());
    }

    @Test
    void detail_showsTheVehicleWithItsOwner() throws Exception {
        Customer owner = inactiveCustomer("Марија", "Детална", "076 290 001");
        Vehicle car = vehicle("VDT 1", "Toyota", "Yaris", 2019, "VNKKG3D3X0A290001", owner, true);

        this.mockMvc.perform(get("/api/vehicles/" + car.getId()).session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(car.getId()))
                .andExpect(jsonPath("$.plate").value("VDT 1"))
                .andExpect(jsonPath("$.make").value("Toyota"))
                .andExpect(jsonPath("$.model").value("Yaris"))
                .andExpect(jsonPath("$.year").value(2019))
                .andExpect(jsonPath("$.vin").value("VNKKG3D3X0A290001"))
                .andExpect(jsonPath("$.owner.firstName").value("Марија"))
                .andExpect(jsonPath("$.owner.phone").value("+38976290001"))
                .andExpect(jsonPath("$.owner.active").value(false));
    }

    @Test
    void delete_removesTheVehicle() throws Exception {
        Customer owner = customer("Стар", "Сопственик", "076 300 001");
        Vehicle car = vehicle("VDL 1", "Fiat", "Panda", 2003, owner);

        this.mockMvc.perform(withJson(delete("/api/vehicles/delete/" + car.getId()), "").session(this.admin))
                .andExpect(status().isOk());

        this.mockMvc.perform(get("/api/vehicles/" + car.getId()).session(this.admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("VEHICLE_NOT_FOUND"));
        this.mockMvc.perform(get("/api/customers/" + owner.getId()).session(this.admin))
                .andExpect(jsonPath("$.vehicles").isEmpty());
    }

    @Test
    void deactivate_worksForAnyVehicle_andReactivateBringsItBack() throws Exception {
        Customer owner = customer("Стар", "Сопственик", "076 310 001");
        Vehicle car = vehicle("VDA 1", "Fiat", "Panda", 2003, owner);

        this.mockMvc.perform(withJson(post("/api/vehicles/" + car.getId() + "/deactivate"), "").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        this.mockMvc.perform(get("/api/vehicles").param("search", "VDA").session(this.admin))
                .andExpect(jsonPath("$.page.totalElements").value(0));

        this.mockMvc.perform(withJson(post("/api/vehicles/" + car.getId() + "/reactivate"), "").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
        this.mockMvc.perform(get("/api/vehicles").param("search", "VDA").session(this.admin))
                .andExpect(jsonPath("$.content[*].id", contains(ids(car))));
    }

    @Test
    void everyCallWithAnUnknownVehicle_isNotFound() throws Exception {
        Customer owner = customer("Стар", "Сопственик", "076 320 001");
        String fields = json("plate", "VNF 1", "makeId", make("Fiat").getId(), "model", "Panda", "year", 2003);
        for (ResultActions result : List.of(
                this.mockMvc.perform(get("/api/vehicles/999999").session(this.admin)),
                this.mockMvc.perform(withJson(put("/api/vehicles/edit/999999"), fields).session(this.admin)),
                this.mockMvc.perform(withJson(post("/api/vehicles/999999/change-owner"),
                        json("ownerId", owner.getId())).session(this.admin)),
                this.mockMvc.perform(withJson(delete("/api/vehicles/delete/999999"), "").session(this.admin)),
                this.mockMvc.perform(withJson(post("/api/vehicles/999999/deactivate"), "").session(this.admin)),
                this.mockMvc.perform(withJson(post("/api/vehicles/999999/reactivate"), "").session(this.admin)))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("VEHICLE_NOT_FOUND"));
        }
    }

    @Test
    void list_is20PerPage_sortedByPlateIgnoringSpacesAndDashes() throws Exception {
        Customer owner = customer("Возен", "Парк", "076 330 001");
        for (int number = 120; number >= 100; number--) {
            vehicle((number % 2 == 0 ? "VPG %d" : "VPG-%d").formatted(number), "Fiat", "Panda", 2010, owner);
        }

        this.mockMvc.perform(get("/api/vehicles").param("search", "VPG").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(21))
                .andExpect(jsonPath("$.page.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(20))
                .andExpect(jsonPath("$.content[0].plate").value("VPG 100"))
                .andExpect(jsonPath("$.content[1].plate").value("VPG-101"))
                .andExpect(jsonPath("$.content[19].plate").value("VPG-119"));
        this.mockMvc.perform(get("/api/vehicles").param("search", "VPG").param("page", "1").session(this.admin))
                .andExpect(jsonPath("$.content[*].plate", contains("VPG 120")));
    }

    @Test
    void list_sortedByMakeModelYearOrOwner_eitherWay() throws Exception {
        Vehicle opel = vehicle("VSR 1", "Opel", "Golf", 2010, customer("Ана", "Велков", "076 340 001"));
        Vehicle audi = vehicle("VSR 2", "Audi", "Polo", 2020, customer("Ана", "Андов", "076 340 002"));
        Vehicle fiat = vehicle("VSR 3", "Fiat", "Astra", 2005, customer("Ана", "Бошков", "076 340 003"));

        expectOrder(null, opel, audi, fiat);
        expectOrder("plate,desc", fiat, audi, opel);
        expectOrder("make", audi, fiat, opel);
        expectOrder("make,desc", opel, fiat, audi);
        expectOrder("model", fiat, opel, audi);
        expectOrder("model,desc", audi, opel, fiat);
        expectOrder("year", fiat, opel, audi);
        expectOrder("year,desc", audi, opel, fiat);
        expectOrder("owner", audi, fiat, opel);
        expectOrder("owner,desc", opel, fiat, audi);
    }

    @Test
    void list_sortedByAFieldItDoesNotOffer_isRefused() throws Exception {
        for (String field : new String[]{"id", "vin", "notes", "fuelType", "plateKey"}) {
            this.mockMvc.perform(get("/api/vehicles").param("sort", field).session(this.admin))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("SORT_NOT_SUPPORTED"))
                    .andExpect(jsonPath("$.details.sort").value(field));
        }
    }

    @Test
    void inactiveSwitch_addsTheInactiveVehicles_markedInactive_inTheSameOrder() throws Exception {
        Customer owner = customer("Прекинувач", "Возила", "076 350 001");
        vehicle("VSW 1", "Fiat", "Panda", 2010, owner);
        inactiveVehicle("VSW 2", "Fiat", "Panda", 2010, owner);
        vehicle("VSW 3", "Fiat", "Panda", 2010, owner);

        this.mockMvc.perform(get("/api/vehicles").param("search", "VSW").session(this.admin))
                .andExpect(jsonPath("$.content[*].plate", contains("VSW 1", "VSW 3")));
        this.mockMvc.perform(get("/api/vehicles").param("search", "VSW").param("includeInactive", "true")
                        .session(this.admin))
                .andExpect(jsonPath("$.content[*].plate", contains("VSW 1", "VSW 2", "VSW 3")))
                .andExpect(jsonPath("$.content[*].active", contains(true, false, true)));
    }

    @Test
    void anInactiveCustomersCars_areListed_withTheOwnerMarkedInactive() throws Exception {
        Customer owner = inactiveCustomer("Зоран", "Неактивен", "076 360 001");
        Vehicle car = vehicle("VIO 1", "Fiat", "Doblo", 2014, owner);

        this.mockMvc.perform(get("/api/vehicles").param("search", "VIO").session(this.admin))
                .andExpect(jsonPath("$.content[*].id", contains(ids(car))))
                .andExpect(jsonPath("$.content[0].active").value(true))
                .andExpect(jsonPath("$.content[0].owner.active").value(false));
    }

    @Test
    void search_findsPartOfThePlate_ignoringSpacesDashesAndCase() throws Exception {
        Vehicle car = vehicle("KU 3456 TE", "Volkswagen", "Golf", 2015, customer("Ана", "Кумановска", "076 370 001"));

        for (String text : new String[]{"ku3456", "KU 3456", "3456-te", "Ku-34 56"}) {
            this.mockMvc.perform(get("/api/vehicles").param("search", text).session(this.admin))
                    .andExpect(jsonPath(withId("$.content[%s].plate", car)).value("KU 3456 TE"));
        }
    }

    @Test
    void search_findsPartOfTheOwnersNameInEitherOrder_ignoringCase() throws Exception {
        Vehicle car = vehicle("VNM 1", "Kia", "Ceed", 2017, customer("Ивана", "Цветковска", "076 380 001"));

        for (String text : new String[]{"цветковска", "Ивана Цвет", "Цветковска Ивана", "ЦВЕТКОВСКА"}) {
            this.mockMvc.perform(get("/api/vehicles").param("search", text).session(this.admin))
                    .andExpect(jsonPath("$.content[*].id", contains(ids(car))));
        }
    }

    @Test
    void search_matchesPercentUnderscoreAndExclamationAsTyped() throws Exception {
        vehicle("VSX 1", "Kia", "Rio", 2011, customer("Знак", "Посебен", "076 390 001"));

        for (String text : new String[]{"%", "_", "!", "VS_1", "V%1"}) {
            this.mockMvc.perform(get("/api/vehicles").param("search", text).session(this.admin))
                    .andExpect(jsonPath("$.page.totalElements").value(0));
        }
    }

    @Test
    void aVehicleAddedThroughTheApi_recordsTheAdminAsCreator() throws Exception {
        Customer owner = customer("Ревизија", "Возило", "076 400 001");
        Integer id = read(addVehicle(owner, "VAU 1", "Fiat", "Panda", 2003, null, null, null)
                .andExpect(status().isOk()), "$.id");

        User admin = this.userRepository.findByUsername(ADMIN).orElseThrow();
        this.transactionTemplate.executeWithoutResult(transaction -> {
            Vehicle saved = this.vehicleRepository.findById(id.longValue()).orElseThrow();
            assertThat(saved.getCreatedBy().getId()).isEqualTo(admin.getId());
            assertThat(saved.getChangedBy().getId()).isEqualTo(admin.getId());
        });
    }

    private ResultActions addVehicle(Customer owner, String plate, String make, String model, int year, String vin,
                                     String fuelType, String notes) throws Exception {
        return this.mockMvc.perform(withJson(post("/api/vehicles/add"), json("ownerId", owner.getId(), "plate", plate,
                "makeId", make(make).getId(), "model", model, "year", year, "vin", vin, "fuelType", fuelType,
                "notes", notes)).session(this.admin));
    }

    private ResultActions editVehicle(Vehicle vehicle, String plate, String model, int year, String vin)
            throws Exception {
        return this.mockMvc.perform(withJson(put("/api/vehicles/edit/" + vehicle.getId()), json("plate", plate,
                "makeId", make("Volkswagen").getId(), "model", model, "year", year, "vin", vin)).session(this.admin));
    }

    private ResultActions changeOwner(Vehicle vehicle, Long ownerId) throws Exception {
        return this.mockMvc.perform(withJson(post("/api/vehicles/" + vehicle.getId() + "/change-owner"),
                json("ownerId", ownerId)).session(this.admin));
    }

    private void expectOrder(String sort, Vehicle... expected) throws Exception {
        var request = get("/api/vehicles").param("search", "VSR").session(this.admin);
        if (sort != null) {
            request.param("sort", sort);
        }
        this.mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains(ids(expected))));
    }
}
