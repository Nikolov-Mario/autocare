package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The customers screen's API: the list with its search, inactive switch, order and paging; the detail with the
 * customer's vehicles; add and edit with the phone, email and field rules; delete versus deactivate.
 * <p>
 * Phones in this class start with 075; plates with CU.
 */
class CustomerApiTest extends RecordsApiTestSupport {

    private static final String PHONE_FORM =
            "Внесете број како 070 123 456 или +389 70 123 456. Странски број почнува со +, на пр. +49 30 1234567.";

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void list_is20PerPage_sortedByLastNameThenFirstName() throws Exception {
        List<String> lastNames = List.of("Андов", "Бошков", "Велков", "Гоцев", "Давчев", "Ефремов", "Жеков", "Зафиров",
                "Илиев", "Костов", "Лазаров", "Митев", "Новев", "Огненов", "Пешев", "Ристов", "Стоев", "Тодоров",
                "Урошев", "Филипов", "Христов");
        for (int i = lastNames.size() - 1; i >= 0; i--) {
            customer("Петар", lastNames.get(i), "075 100 0%02d".formatted(i));
        }
        customer("Ана", "Андов", "075 100 099");

        this.mockMvc.perform(get("/api/customers").param("search", "07510").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(22))
                .andExpect(jsonPath("$.page.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(20))
                .andExpect(jsonPath("$.content[0].lastName").value("Андов"))
                .andExpect(jsonPath("$.content[0].firstName").value("Ана"))
                .andExpect(jsonPath("$.content[1].lastName").value("Андов"))
                .andExpect(jsonPath("$.content[1].firstName").value("Петар"))
                .andExpect(jsonPath("$.content[19].lastName").value("Урошев"));
        this.mockMvc.perform(get("/api/customers").param("search", "07510").param("page", "1").session(this.admin))
                .andExpect(jsonPath("$.content[*].lastName", contains("Филипов", "Христов")));
    }

    @Test
    void list_sortedByFirstName_eitherWay() throws Exception {
        customer("Васил", "Андов", "075 110 001");
        customer("Ана", "Бошков", "075 110 002");
        customer("Борис", "Велков", "075 110 003");

        sorted("07511", "firstName").andExpect(jsonPath("$.content[*].firstName", contains("Ана", "Борис", "Васил")));
        sorted("07511", "firstName,desc").andExpect(jsonPath("$.content[*].firstName", contains("Васил", "Борис", "Ана")));
    }

    @Test
    void list_sortedByPhone_eitherWay() throws Exception {
        customer("Ана", "Андов", "075 120 003");
        customer("Ана", "Бошков", "075 120 001");
        customer("Ана", "Велков", "075 120 002");

        sorted("07512", "phone").andExpect(jsonPath("$.content[*].phone",
                contains("+38975120001", "+38975120002", "+38975120003")));
        sorted("07512", "phone,desc").andExpect(jsonPath("$.content[*].phone",
                contains("+38975120003", "+38975120002", "+38975120001")));
    }

    @Test
    void list_sortedByEmail_eitherWay_withEmptyEmailsLast() throws Exception {
        withEmail(customer("Ана", "Андов", "075 130 001"), "b@mail.mk");
        customer("Ана", "Бошков", "075 130 002");
        withEmail(customer("Ана", "Велков", "075 130 003"), "a@mail.mk");

        sorted("07513", "email").andExpect(jsonPath("$.content[*].lastName", contains("Велков", "Андов", "Бошков")));
        sorted("07513", "email,desc").andExpect(jsonPath("$.content[*].lastName", contains("Андов", "Велков", "Бошков")));
    }

    @Test
    void list_sortedByAFieldItDoesNotOffer_isRefused() throws Exception {
        for (String field : new String[]{"id", "notes", "address", "active"}) {
            this.mockMvc.perform(get("/api/customers").param("sort", field).session(this.admin))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("SORT_NOT_SUPPORTED"))
                    .andExpect(jsonPath("$.message").value("Листата не може да се подреди по ова поле."))
                    .andExpect(jsonPath("$.details.sort").value(field));
        }
    }

    @Test
    void inactiveSwitch_addsTheInactiveCustomers_markedInactive_inTheSameOrder() throws Exception {
        customer("Ана", "Андов", "075 140 001");
        inactiveCustomer("Ана", "Бошков", "075 140 002");
        customer("Ана", "Велков", "075 140 003");

        this.mockMvc.perform(get("/api/customers").param("search", "07514").session(this.admin))
                .andExpect(jsonPath("$.content[*].lastName", contains("Андов", "Велков")));
        this.mockMvc.perform(get("/api/customers").param("search", "07514").param("includeInactive", "true")
                        .session(this.admin))
                .andExpect(jsonPath("$.content[*].lastName", contains("Андов", "Бошков", "Велков")))
                .andExpect(jsonPath("$.content[*].active", contains(true, false, true)));
    }

    @Test
    void search_findsPartOfTheFullNameInEitherOrder_ignoringCase() throws Exception {
        Customer ana = customer("Ана", "Петровска", "070 123 456");

        for (String text : new String[]{"Петровска", "ана", "Ана Петр", "Петровска Ана", "ПЕТРОВСКА", "  ана   петровска "}) {
            this.mockMvc.perform(get("/api/customers").param("search", text).session(this.admin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath(withId("$.content[%s].phone", ana)).value("+38970123456"));
        }
    }

    @Test
    void search_readsThePhoneLikeTheForm() throws Exception {
        Customer ana = customer("Ана", "Петровска", "070 123 456");

        for (String text : new String[]{"070123", "+389 70 12", "070 123 456", "070/123-456"}) {
            this.mockMvc.perform(get("/api/customers").param("search", text).session(this.admin))
                    .andExpect(jsonPath(withId("$.content[%s].lastName", ana)).value("Петровска"));
        }
    }

    @Test
    void search_ofDigitsWithoutALeadingZeroOrPlus_findsThemAnywhereInTheNumber() throws Exception {
        Customer mobile = customer("Ана", "Андов", "075 654 321");
        Customer landline = customer("Ана", "Бошков", "02 3654 321");
        Customer foreign = customer("Ана", "Велков", "+49 30 654321");

        this.mockMvc.perform(get("/api/customers").param("search", "654 321").session(this.admin))
                .andExpect(jsonPath("$.content[*].id", containsInAnyOrder(ids(mobile, landline, foreign))));
    }

    @Test
    void search_withLettersAndDigits_searchesTheNamesOnly() throws Exception {
        customer("Ана", "Петровска", "070 123 456");

        this.mockMvc.perform(get("/api/customers").param("search", "Ана 070").session(this.admin))
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void search_matchesPercentUnderscoreAndExclamationAsTyped() throws Exception {
        Customer discount = customer("Попуст", "Сто%_!", "075 150 001");

        for (String text : new String[]{"%", "_", "!", "Сто%_!"}) {
            this.mockMvc.perform(get("/api/customers").param("search", text).session(this.admin))
                    .andExpect(jsonPath("$.content[*].id", contains(ids(discount))));
        }
        this.mockMvc.perform(get("/api/customers").param("search", "Ст_%").session(this.admin))
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void add_savesThePhoneNormalised_andTheFieldsTidied() throws Exception {
        this.mockMvc.perform(withJson(post("/api/customers/add"), json("firstName", "  Елена ",
                        "lastName", " Тестовска   Ристовска ", "phone", "075 160 001", "email", " Elena.T@Mail.mk ",
                        "address", "  ", "notes", "")).session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.firstName").value("Елена"))
                .andExpect(jsonPath("$.lastName").value("Тестовска Ристовска"))
                .andExpect(jsonPath("$.phone").value("+38975160001"))
                .andExpect(jsonPath("$.email").value("Elena.T@Mail.mk"))
                .andExpect(jsonPath("$.address").isEmpty())
                .andExpect(jsonPath("$.notes").isEmpty())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.vehicleCount").value(0));
    }

    @Test
    void add_withAForeignNumber_keepsItsPlus() throws Exception {
        addCustomer("+49 30 1234567", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("+49301234567"));
    }

    @Test
    void add_withAPhoneInARefusedForm_isRefused_showingTheExpectedForm() throws Exception {
        for (String phone : new String[]{"0038975170001", "75170001", "+389 075 170 001", "075 ABC 001",
                "49 30 1234567", "+123456", "+1234567890123456"}) {
            addCustomer(phone, null)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.fieldErrors.phone").value(PHONE_FORM));
        }
        addCustomer(" ", null).andExpect(jsonPath("$.fieldErrors.phone").value("Внесете телефонски број."));
    }

    @Test
    void add_withAPhoneAnActiveCustomerHas_inAnotherForm_isRefused_namingThem() throws Exception {
        Customer existing = customer("Јана", "Зафирова", "075 180 001");

        addCustomer("+389 75 180-001", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PHONE_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.fieldErrors.phone").value("Клиентот Јана Зафирова веќе го има овој телефонски број."))
                .andExpect(jsonPath("$.details.customerId").value(existing.getId()))
                .andExpect(jsonPath("$.details.inactive").value(false))
                .andExpect(jsonPath("$.details.name").value("Јана Зафирова"));
    }

    @Test
    void add_withThePhoneOfAnInactiveCustomer_isRefused_offeringToReactivateThem() throws Exception {
        Customer existing = inactiveCustomer("Игор", "Стојанов", "075 190 001");

        addCustomer("075/190-001", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PHONE_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.message").value("Неактивниот клиент Игор Стојанов веќе го има овој телефонски "
                        + "број. Можете повторно да го активирате."))
                .andExpect(jsonPath("$.details.customerId").value(existing.getId()))
                .andExpect(jsonPath("$.details.inactive").value(true));
    }

    @Test
    void add_withAnEmailThatDoesNotLookLikeNameAtDomainTld_isRefused() throws Exception {
        for (String email : new String[]{"ana@mail", "ana.mail.mk", "ana@@mail.mk", "ana @mail.mk"}) {
            addCustomer("075 200 001", email)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.email").value("Внесете е-пошта како ana@mail.mk."));
        }
        addCustomer("075 200 001", "ana@mail.mk").andExpect(status().isOk());
    }

    @Test
    void add_atEveryFieldsLimit_isSaved() throws Exception {
        this.mockMvc.perform(withJson(post("/api/customers/add"), json("firstName", "А".repeat(50),
                        "lastName", "Б".repeat(50), "phone", "075 210 001", "email", "a".repeat(92) + "@mail.mk",
                        "address", "В".repeat(200), "notes", "Г".repeat(2000))).session(this.admin))
                .andExpect(status().isOk());
    }

    @Test
    void add_overAnyFieldsLimit_isRefused_sayingTheLimit() throws Exception {
        this.mockMvc.perform(withJson(post("/api/customers/add"), json("firstName", "А".repeat(51),
                        "lastName", "Б".repeat(51), "phone", "075 220 001", "email", "a".repeat(93) + "@mail.mk",
                        "address", "В".repeat(201), "notes", "Г".repeat(2001))).session(this.admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.firstName").value("Името може да има најмногу 50 знаци."))
                .andExpect(jsonPath("$.fieldErrors.lastName").value("Презимето може да има најмногу 50 знаци."))
                .andExpect(jsonPath("$.fieldErrors.email").value("Е-поштата може да има најмногу 100 знаци."))
                .andExpect(jsonPath("$.fieldErrors.address").value("Адресата може да има најмногу 200 знаци."))
                .andExpect(jsonPath("$.fieldErrors.notes").value("Забелешките може да имаат најмногу 2000 знаци."));
    }

    @Test
    void theLimits_countTheTextAsSent_beforeTheEndsAreTrimmed() throws Exception {
        this.mockMvc.perform(withJson(post("/api/customers/add"), json("firstName", " " + "А".repeat(50),
                        "lastName", "Андов", "phone", "075 230 001")).session(this.admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName").value("Името може да има најмногу 50 знаци."));
    }

    @Test
    void add_withoutTheNames_isRefused() throws Exception {
        this.mockMvc.perform(withJson(post("/api/customers/add"),
                        json("firstName", " ", "lastName", null, "phone", "075 240 001")).session(this.admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName").value("Внесете име."))
                .andExpect(jsonPath("$.fieldErrors.lastName").value("Внесете презиме."));
    }

    @Test
    void edit_changesTheFields_andMayKeepItsOwnPhoneInAnotherForm() throws Exception {
        Customer customer = customer("Стар", "Запис", "075 250 001");

        this.mockMvc.perform(withJson(put("/api/customers/edit/" + customer.getId()), json("firstName", "Нов",
                        "lastName", "Запис", "phone", "+389 75 250 001", "email", "nov@mail.mk",
                        "address", "ул. Нова 1", "notes", "Повикај пред 10")).session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(customer.getId()))
                .andExpect(jsonPath("$.firstName").value("Нов"))
                .andExpect(jsonPath("$.phone").value("+38975250001"))
                .andExpect(jsonPath("$.email").value("nov@mail.mk"))
                .andExpect(jsonPath("$.address").value("ул. Нова 1"))
                .andExpect(jsonPath("$.notes").value("Повикај пред 10"));
    }

    @Test
    void edit_toAnotherCustomersPhone_isRefused_andChangesNothing() throws Exception {
        Customer other = customer("Друг", "Клиент", "075 260 001");
        Customer edited = customer("Стар", "Запис", "075 260 002");

        this.mockMvc.perform(withJson(put("/api/customers/edit/" + edited.getId()),
                        json("firstName", "Нов", "lastName", "Запис", "phone", "075 260 001")).session(this.admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PHONE_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.details.customerId").value(other.getId()));

        this.mockMvc.perform(get("/api/customers/" + edited.getId()).session(this.admin))
                .andExpect(jsonPath("$.firstName").value("Стар"))
                .andExpect(jsonPath("$.phone").value("+38975260002"));
    }

    @Test
    void detail_listsAllTheirVehicles_deactivatedOnesMarked_sortedByPlate() throws Exception {
        Customer owner = customer("Зоран", "Димовски", "075 270 001");
        vehicle("CU 300 C", "Volkswagen", "Golf", 2015, owner);
        inactiveVehicle("CU-300-A", "Opel", "Astra", 2008, owner);
        vehicle("CU 300 B", "Audi", "A4", 2019, owner);

        this.mockMvc.perform(get("/api/customers/" + owner.getId()).session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Зоран"))
                .andExpect(jsonPath("$.phone").value("+38975270001"))
                .andExpect(jsonPath("$.vehicles[*].plate", contains("CU-300-A", "CU 300 B", "CU 300 C")))
                .andExpect(jsonPath("$.vehicles[*].active", contains(false, true, true)))
                .andExpect(jsonPath("$.vehicles[0].make").value("Opel"))
                .andExpect(jsonPath("$.vehicles[0].model").value("Astra"))
                .andExpect(jsonPath("$.vehicles[0].year").value(2008));
    }

    @Test
    void detail_ofAnUnknownCustomer_isNotFound() throws Exception {
        this.mockMvc.perform(get("/api/customers/999999").session(this.admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"));
    }

    @Test
    void list_showsHowManyVehiclesEachCustomerHas_deactivatedOnesIncluded() throws Exception {
        Customer owner = customer("Ана", "Андов", "075 280 001");
        customer("Ана", "Бошков", "075 280 002");
        vehicle("CU 280 A", "Volkswagen", "Golf", 2015, owner);
        inactiveVehicle("CU 280 B", "Opel", "Astra", 2008, owner);

        this.mockMvc.perform(get("/api/customers").param("search", "07528").session(this.admin))
                .andExpect(jsonPath("$.content[*].vehicleCount", contains(2, 0)));
    }

    @Test
    void delete_ofACustomerWithoutVehicles_removesThem() throws Exception {
        Customer unused = customer("Без", "Возила", "075 290 001");

        this.mockMvc.perform(withJson(delete("/api/customers/delete/" + unused.getId()), "").session(this.admin))
                .andExpect(status().isOk());

        this.mockMvc.perform(get("/api/customers/" + unused.getId()).session(this.admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_ofACustomerWithVehicles_isRefused_sayingHowMany_evenIfTheyAreDeactivated() throws Exception {
        Customer owner = customer("Зоран", "Сопственик", "075 300 001");
        vehicle("CU 301 A", "Volkswagen", "Golf", 2015, owner);
        inactiveVehicle("CU 301 B", "Opel", "Astra", 2008, owner);

        this.mockMvc.perform(withJson(delete("/api/customers/delete/" + owner.getId()), "").session(this.admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_IN_USE"))
                .andExpect(jsonPath("$.message").value(
                        "Клиентот Зоран Сопственик не може да се избрише: има 2 возила. Можете да го деактивирате."))
                .andExpect(jsonPath("$.details.customerId").value(owner.getId()))
                .andExpect(jsonPath("$.details.vehicleCount").value(2));

        assertThat(this.customerRepository.findById(owner.getId())).isPresent();
    }

    @Test
    void deactivate_worksForACustomerWithVehicles_andReactivateBringsThemBack() throws Exception {
        Customer owner = customer("Ана", "Деактивирана", "075 310 001");
        vehicle("CU 310 A", "Volkswagen", "Golf", 2015, owner);

        this.mockMvc.perform(withJson(post("/api/customers/" + owner.getId() + "/deactivate"), "").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.vehicleCount").value(1));
        this.mockMvc.perform(get("/api/customers").param("search", "07531").session(this.admin))
                .andExpect(jsonPath("$.page.totalElements").value(0));

        this.mockMvc.perform(withJson(post("/api/customers/" + owner.getId() + "/reactivate"), "").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
        this.mockMvc.perform(get("/api/customers").param("search", "07531").session(this.admin))
                .andExpect(jsonPath("$.content[*].id", contains(ids(owner))));
    }

    @Test
    void everyCallWithAnUnknownCustomer_isNotFound() throws Exception {
        String body = json("firstName", "Нов", "lastName", "Клиент", "phone", "075 320 001");
        for (ResultActions result : List.of(
                this.mockMvc.perform(withJson(put("/api/customers/edit/999999"), body).session(this.admin)),
                this.mockMvc.perform(withJson(delete("/api/customers/delete/999999"), "").session(this.admin)),
                this.mockMvc.perform(withJson(post("/api/customers/999999/deactivate"), "").session(this.admin)),
                this.mockMvc.perform(withJson(post("/api/customers/999999/reactivate"), "").session(this.admin)))) {
            result.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"));
        }
    }

    @Test
    void aCustomerAddedOrEditedThroughTheApi_recordsTheAdminAsCreatorAndLastChanger() throws Exception {
        Integer id = read(addCustomer("075 330 001", null).andExpect(status().isOk()), "$.id");
        this.mockMvc.perform(withJson(put("/api/customers/edit/" + id),
                        json("firstName", "Изменет", "lastName", "Клиент", "phone", "075 330 001")).session(this.admin))
                .andExpect(status().isOk());

        User admin = this.userRepository.findByUsername(ADMIN).orElseThrow();
        this.transactionTemplate.executeWithoutResult(transaction -> {
            Customer saved = this.customerRepository.findById(id.longValue()).orElseThrow();
            assertThat(saved.getCreatedBy().getId()).isEqualTo(admin.getId());
            assertThat(saved.getChangedBy().getId()).isEqualTo(admin.getId());
            assertThat(saved.getCreatedAt()).isNotNull();
            assertThat(saved.getChangedAt()).isAfterOrEqualTo(saved.getCreatedAt());
        });
    }

    @Test
    void theRefusalMessages_areInMacedonian() throws Exception {
        addCustomer("0038975340001", null)
                .andExpect(jsonPath("$.message").value("Проверете ги означените полиња."))
                .andExpect(jsonPath("$.fieldErrors.phone", containsString("070 123 456")));
    }

    private ResultActions sorted(String phonePrefix, String sort) throws Exception {
        return this.mockMvc.perform(get("/api/customers").param("search", phonePrefix).param("sort", sort)
                .session(this.admin)).andExpect(status().isOk());
    }

    private ResultActions addCustomer(String phone, String email) throws Exception {
        return this.mockMvc.perform(withJson(post("/api/customers/add"),
                json("firstName", "Нов", "lastName", "Клиент", "phone", phone, "email", email)).session(this.admin));
    }

    private Customer withEmail(Customer customer, String email) {
        customer.setEmail(email);
        return this.customerRepository.save(customer);
    }
}
