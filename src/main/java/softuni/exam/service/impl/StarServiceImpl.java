package softuni.exam.service.impl;

import com.google.gson.Gson;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import softuni.exam.models.dto.ImportStarDTO;
import softuni.exam.models.entity.Constellation;
import softuni.exam.models.entity.Star;
import softuni.exam.models.entity.StarType;
import softuni.exam.repository.ConstellationRepository;
import softuni.exam.repository.StarRepository;
import softuni.exam.service.StarService;
import softuni.exam.util.ValidationUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class StarServiceImpl implements StarService {

    private static final String STARS_FILE_PATH = "src/main/resources/files/json/stars.json";

    private final StarRepository starRepository;
    private final ConstellationRepository constellationRepository;
    private final Gson gson;
    private final ValidationUtil validationUtil;

    @Autowired
    public StarServiceImpl(StarRepository starRepository,
                           ConstellationRepository constellationRepository,
                           Gson gson,
                           ValidationUtil validationUtil) {
        this.starRepository = starRepository;
        this.constellationRepository = constellationRepository;
        this.gson = gson;
        this.validationUtil = validationUtil;
    }

    @Override
    public boolean areImported() {
        return this.starRepository.count() > 0;
    }

    @Override
    public String readStarsFileContent() throws IOException {
        return Files.readString(Path.of(STARS_FILE_PATH));
    }

    @Override
    public String importStars() throws IOException {
        StringBuilder sb = new StringBuilder();

        ImportStarDTO[] starDTOs =
                this.gson.fromJson(readStarsFileContent(), ImportStarDTO[].class);

        for (ImportStarDTO starDTO : starDTOs) {
            boolean isValid = this.validationUtil.isValid(starDTO);

            if (this.starRepository.countByName(starDTO.getName()) > 0) {
                isValid = false;
            }

            StarType starType = null;
            try {
                starType = StarType.valueOf(starDTO.getStarType().toUpperCase());
            } catch (Exception e) {
                isValid = false;
            }

            Optional<Constellation> optionalConstellation =
                    this.constellationRepository.findById(starDTO.getConstellation());

            if (optionalConstellation.isEmpty()) {
                isValid = false;
            }

            if (!isValid) {
                sb.append("Invalid star").append(System.lineSeparator());
                continue;
            }

            Star star = new Star();
            star.setName(starDTO.getName());
            star.setDescription(starDTO.getDescription());
            star.setLightYears(starDTO.getLightYears());
            star.setStarType(starType);
            star.setConstellation(optionalConstellation.get());

            this.starRepository.saveAndFlush(star);

            sb.append(String.format(Locale.US,
                            "Successfully imported star %s - %.2f light years",
                            star.getName(),
                            star.getLightYears()))
                    .append(System.lineSeparator());
        }

        return sb.toString().trim();
    }

    @Override
    public String exportStars() {

        List<Star> stars =
                starRepository.findRedGiantStarsWithoutObserversOrderByLightYears();

        StringBuilder buff = new StringBuilder();

        java.text.DecimalFormatSymbols symbols = new java.text.DecimalFormatSymbols();
        symbols.setDecimalSeparator('.');

        java.text.DecimalFormat df = new java.text.DecimalFormat("0.00", symbols);

        for (Star star : stars) {

            buff.append("Star: ")
                    .append(star.getName())
                    .append(System.lineSeparator());

            buff.append("   *Distance: ")
                    .append(df.format(star.getLightYears()))
                    .append(" light years")
                    .append(System.lineSeparator());

            buff.append("   **Description: ")
                    .append(star.getDescription())
                    .append(System.lineSeparator());

            buff.append("   ***Constellation: ")
                    .append(star.getConstellation().getName())
                    .append(System.lineSeparator());
        }

        return buff.toString().trim();
    }

//    @Override
//    public String exportStars() {
//        StringBuilder sb = new StringBuilder();
//        List<Star> stars = this.starRepository.findAllByStarTypeAndNoObserversOrderByLightYearsAsc(StarType.RED_GIANT);
//        for (Star star : stars) {
//            sb.append("Star: ").append(star.getName()).append(System.lineSeparator());
//            sb.append(String.format(java.util.Locale.US, "*Distance: %.2f light years", star.getLightYears())).append(System.lineSeparator());
//            sb.append("**Description: ").append(star.getDescription()).append(System.lineSeparator());
//            sb.append("***Constellation: ").append(star.getConstellation().getName()).append(System.lineSeparator());
//        }
//        return sb.toString().trim();
//    }
}