package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.dto.MakeDto;
import mk.ukim.finki.autocare.model.dto.MakeResponse;
import mk.ukim.finki.autocare.model.exceptions.MakeAlreadyExistsException;
import mk.ukim.finki.autocare.model.exceptions.MakeInUseException;
import mk.ukim.finki.autocare.model.exceptions.MakeNotFoundException;
import mk.ukim.finki.autocare.repository.MakeRepository;
import mk.ukim.finki.autocare.service.MakeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MakeServiceImpl implements MakeService {

    private final MakeRepository makeRepository;

    public MakeServiceImpl(MakeRepository makeRepository) {
        this.makeRepository = makeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MakeResponse> findAll() {
        return this.makeRepository.findAllWithVehicleCount().stream()
                .map(MakeResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public MakeResponse add(MakeDto dto) {
        String name = normalizeName(dto.name());
        this.makeRepository.findFirstByNameIgnoreCase(name).ifPresent(existing -> {
            throw new MakeAlreadyExistsException(existing);
        });
        return MakeResponse.from(this.makeRepository.save(new Make(name)), 0);
    }

    @Override
    @Transactional
    public MakeResponse edit(Long id, MakeDto dto) {
        Make make = getMake(id);
        String name = normalizeName(dto.name());
        this.makeRepository.findFirstByNameIgnoreCaseAndIdNot(name, id).ifPresent(existing -> {
            throw new MakeAlreadyExistsException(existing);
        });
        make.setName(name);
        return MakeResponse.from(make, this.makeRepository.countVehicles(id));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Make make = getMake(id);
        long vehicleCount = this.makeRepository.countVehicles(id);
        if (vehicleCount > 0) {
            throw new MakeInUseException(make, vehicleCount);
        }
        this.makeRepository.delete(make);
    }

    private Make getMake(Long id) {
        return this.makeRepository.findById(id).orElseThrow(() -> new MakeNotFoundException(id));
    }

    /** "  Alfa   Romeo " → "Alfa Romeo" */
    private static String normalizeName(String name) {
        return name.strip().replaceAll("\\s+", " ");
    }
}
