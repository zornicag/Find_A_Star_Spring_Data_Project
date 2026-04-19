package softuni.exam.service.impl;

import com.google.gson.Gson;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import softuni.exam.models.dto.ImportAstronomerDTO;
import softuni.exam.models.entity.Astronomer;
import softuni.exam.models.entity.Star;
import softuni.exam.repository.AstronomerRepository;
import softuni.exam.repository.StarRepository;
import softuni.exam.service.AstronomerService;
import softuni.exam.util.ValidationUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;

@Service
public class AstronomerServiceImpl implements AstronomerService {

    private static final String ASTRONOMERS_FILE_PATH = "src/main/resources/files/json/astronomers.json";

    private final AstronomerRepository astronomerRepository;
    private final StarRepository starRepository;
    private final Gson gson;
    private final ValidationUtil validationUtil;

    @Autowired
    public AstronomerServiceImpl(AstronomerRepository astronomerRepository,
                                 StarRepository starRepository,
                                 Gson gson,
                                 ValidationUtil validationUtil) {
        this.astronomerRepository = astronomerRepository;
        this.starRepository = starRepository;
        this.gson = gson;
        this.validationUtil = validationUtil;
    }

    @Override
    public boolean areImported() {
        return this.astronomerRepository.count() > 0;
    }

    @Override
    public String readAstronomersFromFile() throws IOException {
        return Files.readString(Path.of(ASTRONOMERS_FILE_PATH));
    }

    @Override
    public String importAstronomers() throws IOException {
        StringBuilder sb = new StringBuilder();

        ImportAstronomerDTO[] astronomerDTOs =
                this.gson.fromJson(readAstronomersFromFile(), ImportAstronomerDTO[].class);

        for (ImportAstronomerDTO astronomerDTO : astronomerDTOs) {
            boolean isValid = this.validationUtil.isValid(astronomerDTO);

            if (this.astronomerRepository.countByFirstNameAndLastName(
                    astronomerDTO.getFirstName(),
                    astronomerDTO.getLastName()) > 0) {
                isValid = false;
            }

            Optional<Star> optionalStar = this.starRepository.findById(astronomerDTO.getObservingStarId());

            if (optionalStar.isEmpty()) {
                isValid = false;
            }

            if (!isValid) {
                sb.append("Invalid astronomer").append(System.lineSeparator());
                continue;
            }

            Astronomer astronomer = new Astronomer();
            astronomer.setFirstName(astronomerDTO.getFirstName());
            astronomer.setLastName(astronomerDTO.getLastName());
            astronomer.setSalary(astronomerDTO.getSalary());
            astronomer.setAverageObservationHours(astronomerDTO.getAverageObservationHours());

            if (astronomerDTO.getBirthday() != null && !astronomerDTO.getBirthday().isBlank()) {
                astronomer.setBirthday(LocalDate.parse(astronomerDTO.getBirthday()));
            }

            astronomer.setObservingStar(optionalStar.get());

            this.astronomerRepository.saveAndFlush(astronomer);

            sb.append(String.format("Successfully imported astronomer %s %s - %.2f",
                            astronomer.getFirstName(),
                            astronomer.getLastName(),
                            astronomerDTO.getAverageObservationHours()))
                    .append(System.lineSeparator());
        }

        return sb.toString().trim();
    }
}