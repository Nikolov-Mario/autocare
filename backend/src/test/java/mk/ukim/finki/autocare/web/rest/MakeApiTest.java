package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The car make catalog: one list sorted by name with each make's vehicle count, read by every logged-in user;
 * the admin adds, renames and deletes an unused make; names are unique ignoring upper/lower case.
 * <p>
 * Phones in this class start with 078; plates with MK. The makes it adds are its own, so the 31 fixed ones stay
 * as they are for the other tests.
 */
class MakeApiTest extends RecordsApiTestSupport {

    private static final String PASSWORD = "lozinka123";

    @Test
    void list_isOneListOfEveryMake_sortedByName() throws Exception {
        ResultActions result = this.mockMvc.perform(get("/api/makes").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.page").doesNotExist());

        List<String> names = read(result, "$[*].name");
        assertThat(names).hasSizeGreaterThanOrEqualTo(31)
                .contains("Alfa Romeo", "Citroën", "Mercedes-Benz", "Škoda", "Zastava");
        // Only makes whose order is the same in H2 and PostgreSQL; where Škoda sorts is checked in the UI review.
        assertThat(names.stream().filter(List.of("Audi", "BMW", "Fiat", "Opel", "Volkswagen", "Zastava")::contains))
                .containsExactly("Audi", "BMW", "Fiat", "Opel", "Volkswagen", "Zastava");
    }

    @Test
    void aMechanic_readsTheSameList() throws Exception {
        createMechanic("mk.reader", "Механичар Читател", PASSWORD);
        MockHttpSession mechanic = loginAndGetSession("mk.reader", PASSWORD);

        String forMechanic = body(this.mockMvc.perform(get("/api/makes").session(mechanic)).andExpect(status().isOk()));
        String forAdmin = body(this.mockMvc.perform(get("/api/makes").session(this.admin)));
        assertThat(forMechanic).isEqualTo(forAdmin);
    }

    @Test
    void list_showsHowManyVehiclesUseEachMake_deactivatedOnesIncluded() throws Exception {
        Make wartburg = make("Wartburg");
        Customer owner = customer("Стар", "Колекционер", "078 100 001");
        vehicle("MK 100 A", "Wartburg", "353", 1985, owner);
        inactiveVehicle("MK 100 B", "Wartburg", "1.3", 1990, owner);

        this.mockMvc.perform(get("/api/makes").session(this.admin))
                .andExpect(jsonPath(withId("$[%s].name", wartburg)).value("Wartburg"))
                .andExpect(jsonPath(withId("$[%s].vehicleCount", wartburg)).value(2));
    }

    @Test
    void add_savesTheName_trimmedWithRunsOfSpacesMadeOne() throws Exception {
        addMake("  Great   Wall  ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Great Wall"))
                .andExpect(jsonPath("$.vehicleCount").value(0));

        assertThat(this.makeRepository.findFirstByNameIgnoreCase("Great Wall")).isPresent();
    }

    @Test
    void add_ofAFixedMakeInAnotherCase_isRefused_namingItAsWritten() throws Exception {
        Make bmw = make("BMW");

        addMake(" bmw ")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MAKE_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.fieldErrors.name").value("Марката „BMW“ веќе постои."))
                .andExpect(jsonPath("$.details.makeId").value(bmw.getId()))
                .andExpect(jsonPath("$.details.name").value("BMW"));
    }

    @Test
    void add_ofAnAddedMakeAgain_inAnotherCase_isRefused() throws Exception {
        addMake("Lada").andExpect(status().isOk());

        addMake("lada")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Марката „Lada“ веќе постои."));
    }

    @Test
    void add_withoutAName_orOver50Characters_isRefused() throws Exception {
        addMake("   ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.name").value("Внесете име на марката."));
        addMake("M".repeat(51))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("Името на марката може да има најмногу 50 знаци."));
        addMake("M".repeat(50)).andExpect(status().isOk());
    }

    @Test
    void rename_toItsOwnNameInAnotherCase_isAllowed() throws Exception {
        Make make = make("Moskvich");

        renameMake(make, "MOSKVICH")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(make.getId()))
                .andExpect(jsonPath("$.name").value("MOSKVICH"));
    }

    @Test
    void rename_toAnotherMakesName_isRefused_andKeepsTheOldName() throws Exception {
        Make trabant = make("Trabant");

        renameMake(trabant, "bmw")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MAKE_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.fieldErrors.name").value("Марката „BMW“ веќе постои."));

        assertThat(this.makeRepository.findById(trabant.getId()).orElseThrow().getName()).isEqualTo("Trabant");
    }

    @Test
    void rename_ofAMakeVehiclesUse_isAllowed_andKeepsTheirCount() throws Exception {
        Make polski = make("Polski Fiat");
        vehicle("MK 200 A", "Polski Fiat", "125p", 1978, customer("Стар", "Возач", "078 200 001"));

        renameMake(polski, "  Polski   FSO ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Polski FSO"))
                .andExpect(jsonPath("$.vehicleCount").value(1));
    }

    @Test
    void delete_ofAnUnusedMake_removesItFromTheList() throws Exception {
        Make unused = make("Unused Motors");

        this.mockMvc.perform(withJson(delete("/api/makes/delete/" + unused.getId()), "").session(this.admin))
                .andExpect(status().isOk());

        this.mockMvc.perform(get("/api/makes").session(this.admin))
                .andExpect(jsonPath(withId("$[%s]", unused)).isEmpty());
    }

    @Test
    void delete_ofAMakeVehiclesUse_isRefused_sayingHowMany_deactivatedOnesIncluded() throws Exception {
        Make used = make("Yugo Koral");
        Customer owner = customer("Стар", "Сопственик", "078 300 001");
        vehicle("MK 300 A", "Yugo Koral", "45", 1988, owner);
        inactiveVehicle("MK 300 B", "Yugo Koral", "55", 1990, owner);

        this.mockMvc.perform(withJson(delete("/api/makes/delete/" + used.getId()), "").session(this.admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MAKE_IN_USE"))
                .andExpect(jsonPath("$.message").value("Марката „Yugo Koral“ не може да се избрише: ја користат 2 возила."))
                .andExpect(jsonPath("$.details.makeId").value(used.getId()))
                .andExpect(jsonPath("$.details.vehicleCount").value(2));

        assertThat(this.makeRepository.findById(used.getId())).isPresent();
    }

    @Test
    void renameOrDelete_ofAnUnknownMake_isNotFound() throws Exception {
        this.mockMvc.perform(withJson(put("/api/makes/edit/999999"), json("name", "Нова")).session(this.admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MAKE_NOT_FOUND"));
        this.mockMvc.perform(withJson(delete("/api/makes/delete/999999"), "").session(this.admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MAKE_NOT_FOUND"));
    }

    @Test
    void aMechanic_readsTheList_butGets403OnAddRenameAndDelete_andNothingChanges() throws Exception {
        Make make = make("Mechanic Proof");
        createMechanic("mk.mechanic", "Механичар Марки", PASSWORD);
        MockHttpSession mechanic = loginAndGetSession("mk.mechanic", PASSWORD);

        this.mockMvc.perform(get("/api/makes").session(mechanic)).andExpect(status().isOk());
        this.mockMvc.perform(withJson(post("/api/makes/add"), json("name", "Sneaky")).session(mechanic))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        this.mockMvc.perform(withJson(put("/api/makes/edit/" + make.getId()), json("name", "Renamed")).session(mechanic))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(withJson(delete("/api/makes/delete/" + make.getId()), "").session(mechanic))
                .andExpect(status().isForbidden());

        assertThat(this.makeRepository.findFirstByNameIgnoreCase("Sneaky")).isEmpty();
        assertThat(this.makeRepository.findById(make.getId()).orElseThrow().getName()).isEqualTo("Mechanic Proof");
    }

    private ResultActions addMake(String name) throws Exception {
        return this.mockMvc.perform(withJson(post("/api/makes/add"), json("name", name)).session(this.admin));
    }

    private ResultActions renameMake(Make make, String name) throws Exception {
        return this.mockMvc.perform(withJson(put("/api/makes/edit/" + make.getId()), json("name", name))
                .session(this.admin));
    }
}
