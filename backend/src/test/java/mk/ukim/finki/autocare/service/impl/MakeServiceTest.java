package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.dto.MakeDto;
import mk.ukim.finki.autocare.model.dto.MakeResponse;
import mk.ukim.finki.autocare.model.exceptions.MakeAlreadyExistsException;
import mk.ukim.finki.autocare.model.exceptions.MakeInUseException;
import mk.ukim.finki.autocare.model.exceptions.MakeNotFoundException;
import mk.ukim.finki.autocare.repository.MakeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The make rules in the service: names trimmed with runs of spaces made one, unique ignoring upper/lower case,
 * a make renamed to its own name in another case, and only an unused make deleted.
 */
@ExtendWith(MockitoExtension.class)
class MakeServiceTest {

    @Mock
    private MakeRepository makeRepository;

    private MakeServiceImpl service;

    @BeforeEach
    void setUp() {
        this.service = new MakeServiceImpl(this.makeRepository);
    }

    @Test
    void add_trimsTheName_andMakesRunsOfSpacesOne() {
        when(this.makeRepository.findFirstByNameIgnoreCase("Great Wall")).thenReturn(Optional.empty());
        when(this.makeRepository.save(any(Make.class))).thenAnswer(call -> call.getArgument(0));

        MakeResponse added = this.service.add(new MakeDto("  Great   Wall "));

        assertThat(added.name()).isEqualTo("Great Wall");
        assertThat(added.vehicleCount()).isZero();
    }

    @Test
    void add_ofANameThatExistsInAnotherCase_isRefused_namingTheMakeAsWritten() {
        when(this.makeRepository.findFirstByNameIgnoreCase("bmw")).thenReturn(Optional.of(make(3L, "BMW")));

        assertThatThrownBy(() -> this.service.add(new MakeDto(" bmw ")))
                .isInstanceOfSatisfying(MakeAlreadyExistsException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("MAKE_ALREADY_EXISTS");
                    assertThat(ex.getField()).isEqualTo("name");
                    assertThat(ex.getMessage()).isEqualTo("Марката „BMW“ веќе постои.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("makeId", 3L, "name", "BMW"));
                });
        verify(this.makeRepository, never()).save(any());
    }

    @Test
    void rename_toItsOwnNameInAnotherCase_isAllowed() {
        Make bmw = make(3L, "Bmw");
        when(this.makeRepository.findById(3L)).thenReturn(Optional.of(bmw));
        when(this.makeRepository.findFirstByNameIgnoreCaseAndIdNot("BMW", 3L)).thenReturn(Optional.empty());
        when(this.makeRepository.countVehicles(3L)).thenReturn(5L);

        MakeResponse renamed = this.service.edit(3L, new MakeDto("BMW"));

        assertThat(renamed.name()).isEqualTo("BMW");
        assertThat(renamed.vehicleCount()).isEqualTo(5);
        assertThat(bmw.getName()).isEqualTo("BMW");
    }

    @Test
    void rename_toAnotherMakesName_isRefused_andKeepsTheOldName() {
        Make lada = make(40L, "Lada");
        when(this.makeRepository.findById(40L)).thenReturn(Optional.of(lada));
        when(this.makeRepository.findFirstByNameIgnoreCaseAndIdNot("bmw", 40L)).thenReturn(Optional.of(make(3L, "BMW")));

        assertThatThrownBy(() -> this.service.edit(40L, new MakeDto("bmw")))
                .isInstanceOfSatisfying(MakeAlreadyExistsException.class,
                        ex -> assertThat(ex.getMessage()).isEqualTo("Марката „BMW“ веќе постои."));
        assertThat(lada.getName()).isEqualTo("Lada");
    }

    @Test
    void delete_ofAMakeVehiclesUse_isRefused_sayingHowMany() {
        when(this.makeRepository.findById(29L)).thenReturn(Optional.of(make(29L, "Volkswagen")));
        when(this.makeRepository.countVehicles(29L)).thenReturn(12L);

        assertThatThrownBy(() -> this.service.delete(29L))
                .isInstanceOfSatisfying(MakeInUseException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("MAKE_IN_USE");
                    assertThat(ex.getMessage())
                            .isEqualTo("Марката „Volkswagen“ не може да се избрише: ја користат 12 возила.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("makeId", 29L, "vehicleCount", 12L));
                });
        verify(this.makeRepository, never()).delete(any());
    }

    @Test
    void delete_ofAMakeOneVehicleUses_isRefused_inTheSingular() {
        when(this.makeRepository.findById(30L)).thenReturn(Optional.of(make(30L, "Volvo")));
        when(this.makeRepository.countVehicles(30L)).thenReturn(1L);

        assertThatThrownBy(() -> this.service.delete(30L))
                .hasMessage("Марката „Volvo“ не може да се избрише: ја користи едно возило.");
    }

    @Test
    void delete_ofAnUnusedMake_deletesIt() {
        Make lada = make(40L, "Lada");
        when(this.makeRepository.findById(40L)).thenReturn(Optional.of(lada));
        when(this.makeRepository.countVehicles(40L)).thenReturn(0L);

        this.service.delete(40L);

        ArgumentCaptor<Make> deleted = ArgumentCaptor.forClass(Make.class);
        verify(this.makeRepository).delete(deleted.capture());
        assertThat(deleted.getValue()).isSameAs(lada);
    }

    @Test
    void anUnknownMake_isNotFound() {
        when(this.makeRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> this.service.edit(404L, new MakeDto("Lada"))).isInstanceOf(MakeNotFoundException.class);
        assertThatThrownBy(() -> this.service.delete(404L))
                .isInstanceOfSatisfying(MakeNotFoundException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("MAKE_NOT_FOUND");
                });
    }

    private static Make make(Long id, String name) {
        Make make = new Make(name);
        make.setId(id);
        return make;
    }
}
