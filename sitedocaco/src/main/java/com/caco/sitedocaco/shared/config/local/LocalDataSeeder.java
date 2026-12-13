package com.caco.sitedocaco.shared.config.local;

import com.caco.sitedocaco.features.events.entity.Event;
import com.caco.sitedocaco.features.events.entity.EventGalleryItem;
import com.caco.sitedocaco.features.events.entity.Location;
import com.caco.sitedocaco.features.events.repository.EventGalleryItemRepository;
import com.caco.sitedocaco.features.events.repository.EventRepository;
import com.caco.sitedocaco.features.events.repository.LocationRepository;
import com.caco.sitedocaco.features.exams.entity.Exam;
import com.caco.sitedocaco.features.exams.entity.ExamType;
import com.caco.sitedocaco.features.exams.entity.Professor;
import com.caco.sitedocaco.features.exams.entity.Subject;
import com.caco.sitedocaco.features.exams.repository.ExamRepository;
import com.caco.sitedocaco.features.exams.repository.ExamTypeRepository;
import com.caco.sitedocaco.features.exams.repository.ProfessorRepository;
import com.caco.sitedocaco.features.exams.repository.SubjectRepository;
import com.caco.sitedocaco.features.forms.entity.*;
import com.caco.sitedocaco.features.forms.repository.FormOptionRepository;
import com.caco.sitedocaco.features.forms.repository.FormQuestionRepository;
import com.caco.sitedocaco.features.forms.repository.FormRepository;
import com.caco.sitedocaco.features.forms.repository.OptionSetRepository;
import com.caco.sitedocaco.features.home.entity.Banner;
import com.caco.sitedocaco.features.home.entity.Warning;
import com.caco.sitedocaco.features.home.repository.BannerRepository;
import com.caco.sitedocaco.features.home.repository.WarningRepository;
import com.caco.sitedocaco.features.news.entity.News;
import com.caco.sitedocaco.features.news.repository.NewsRepository;
import com.caco.sitedocaco.features.stickers.entity.RedemptionCode;
import com.caco.sitedocaco.features.stickers.entity.Sticker;
import com.caco.sitedocaco.features.stickers.entity.UserSticker;
import com.caco.sitedocaco.features.stickers.repository.RedemptionCodeRepository;
import com.caco.sitedocaco.features.stickers.repository.StickerRepository;
import com.caco.sitedocaco.features.stickers.repository.UserStickerRepository;
import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.users.entity.UserProfile;
import com.caco.sitedocaco.features.users.repository.UserProfileRepository;
import com.caco.sitedocaco.features.users.repository.UserRepository;
import com.caco.sitedocaco.features.whatsapp.entity.WhatsAppGroup;
import com.caco.sitedocaco.features.whatsapp.repository.WhatsAppGroupRepository;
import com.caco.sitedocaco.shared.entity.CourseType;
import com.caco.sitedocaco.shared.entity.SeverityLevel;
import com.caco.sitedocaco.shared.storage.FileStorage;
import com.caco.sitedocaco.shared.storage.UploadRequest;
import com.caco.sitedocaco.shared.storage.kind.DocumentKind;
import com.caco.sitedocaco.shared.storage.kind.FileKind;
import com.caco.sitedocaco.shared.storage.kind.ImageKind;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Preenche o banco local quando ele está vazio. Para recomeçar, apague a pasta {@code sitedocaco/data}.
 * Criou uma funcionalidade nova? Acrescente aqui um exemplo dela. Todo o conteúdo é fictício.
 */
@Slf4j
@Component
@Profile("local")
@RequiredArgsConstructor
public class LocalDataSeeder implements ApplicationRunner {

    private final FileStorage fileStorage;
    private final UserRepository users;
    private final UserProfileRepository profiles;
    private final NewsRepository news;
    private final EventRepository events;
    private final EventGalleryItemRepository gallery;
    private final LocationRepository locations;
    private final BannerRepository banners;
    private final WarningRepository warnings;
    private final SubjectRepository subjects;
    private final ProfessorRepository professors;
    private final ExamRepository exams;
    private final ExamTypeRepository examTypes;
    private final StickerRepository stickers;
    private final UserStickerRepository userStickers;
    private final RedemptionCodeRepository redemptionCodes;
    private final WhatsAppGroupRepository whatsAppGroups;
    private final OptionSetRepository optionSets;
    private final FormOptionRepository formOptions;
    private final FormRepository forms;
    private final FormQuestionRepository formQuestions;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) return;

        Map<LocalUser, User> created = seedUsers();
        seedNews(created.get(LocalUser.EDITOR));
        Event pastEvent = seedEvents();
        seedHome();
        seedExams();
        seedStickers(pastEvent, created.get(LocalUser.STUDENT));
        seedWhatsAppGroups();
        seedForm();
        log.info("Banco local preenchido com dados de exemplo.");
    }

    private Map<LocalUser, User> seedUsers() {
        Map<LocalUser, User> created = new java.util.EnumMap<>(LocalUser.class);
        for (LocalUser localUser : LocalUser.values()) {
            User user = new User();
            user.setEmail(LocalUser.email(localUser.alias));
            user.setUsername(localUser.label);
            user.setRole(localUser.role);
            created.put(localUser, users.save(user));

            UserProfile profile = new UserProfile();
            profile.setUser(user);
            profile.setCourse(CourseType.CIENCIAS_DA_COMPUTACAO);
            profile.setEntryYear(LocalDateTime.now().getYear() - 1);
            profiles.save(profile);
        }
        return created;
    }

    private void seedNews(User author) {
        String[] titles = {"Bem-vindos ao ambiente local", "Semana de recepção", "Assembleia geral"};
        for (int i = 0; i < titles.length; i++) {
            news.save(News.builder()
                    .title(titles[i])
                    .slug("noticia-exemplo-" + (i + 1))
                    .summary("Resumo da notícia de exemplo " + (i + 1) + ".")
                    .content("## " + titles[i] + "\n\nTexto de exemplo em **Markdown**.")
                    .coverImage(image(ImageKind.NEWS_COVER, 600, 400, new Color(40, 90, 160)))
                    .author(author)
                    .publishDate(LocalDateTime.now().minusDays(i + 1))
                    .build());
        }
    }

    /** @return o evento que já passou */
    private Event seedEvents() {
        LocalDateTime now = LocalDateTime.now();
        Location location = new Location();
        location.setName("IC-3");
        location.setAddress("Av. Albert Einstein, 1251 - Cidade Universitária, Campinas - SP");
        location.setLocationUrl("https://maps.google.com/?q=IC+Unicamp");
        locations.save(location);

        Event past = event("Churrasco da Computação", "churrasco-exemplo", location, now.minusDays(30), Event.EventStatus.ENDED);
        event("Feira de projetos", "feira-exemplo", location, now.minusHours(1), Event.EventStatus.HAPPENING);
        event("Maratona de programação", "maratona-exemplo", location, now.plusDays(14), Event.EventStatus.SCHEDULED);

        EventGalleryItem item = new EventGalleryItem();
        item.setEvent(past);
        item.setMediaUrl(image(ImageKind.GALLERY_ITEM, 800, 600, new Color(150, 80, 60)));
        item.setType(EventGalleryItem.MediaType.IMAGE);
        item.setCaption("Foto de exemplo");
        gallery.save(item);
        return past;
    }

    private Event event(String title, String slug, Location location, LocalDateTime start, Event.EventStatus status) {
        Event event = new Event();
        event.setTitle(title);
        event.setSlug(slug);
        event.setDescription("Descrição de exemplo para **" + title + "**.");
        event.setStartDate(start);
        event.setEndDate(start.plusHours(4));
        event.setLocation(location);
        event.setCoverImage(image(ImageKind.EVENT_COVER, 800, 600, new Color(60, 130, 90)));
        event.setType(Event.EventType.CACO);
        event.setImportance(Event.EventImportance.MAJOR);
        event.setStatus(status);
        return events.save(event);
    }

    private void seedHome() {
        Color[] colors = {new Color(90, 60, 140), new Color(180, 120, 30)};
        for (int i = 0; i < colors.length; i++) {
            Banner banner = new Banner();
            banner.setTitle("Banner de exemplo " + (i + 1));
            banner.setImageUrl(image(ImageKind.BANNER, 1260, 540, colors[i]));
            banner.setTargetLink("https://www.ic.unicamp.br/");
            banner.setDisplayOrder(i + 1);
            banner.setActive(true);
            banners.save(banner);
        }

        Warning warning = new Warning();
        warning.setMarkdownText("Este é um **aviso de exemplo** do ambiente local.");
        warning.setSeverityLevel(SeverityLevel.MEDIUM);
        warning.setStartsAt(LocalDateTime.now().minusDays(1));
        warning.setExpiresAt(LocalDateTime.now().plusYears(1));
        warnings.save(warning);
    }

    private void seedExams() {
        Professor professor = new Professor();
        professor.setName("Professor Exemplo");
        professors.save(professor);

        String[] names = {"P1", "P2", "P3", "Exame", "Testinho", "Sub", "Outros"};
        List<ExamType> types = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            ExamType type = new ExamType();
            type.setName(names[i]);
            type.setDisplayOrder(i + 1);
            types.add(examTypes.save(type));
        }

        String pdfUrl = store(DocumentKind.EXAM_PDF, pdf(), "prova.pdf", "application/pdf");
        String[][] list = {{"MC102", "Algoritmos e Programação de Computadores"}, {"MC202", "Estruturas de Dados"}};
        for (String[] data : list) {
            Subject subject = new Subject();
            subject.setSubjectCode(data[0]);
            subject.setName(data[1]);
            subject = subjects.save(subject);

            for (ExamType type : types.subList(0, 2)) {
                Exam exam = new Exam();
                exam.setSubject(subject);
                exam.setProfessor(professor);
                exam.setYear(LocalDateTime.now().getYear() - 1);
                exam.setType(type);
                exam.setFileUrl(pdfUrl);
                exams.save(exam);
            }
        }
    }

    private void seedStickers(Event event, User student) {
        Sticker owned = sticker("Adesivo do Churrasco", event, new Color(200, 70, 50));
        Sticker toClaim = sticker("Adesivo para resgatar", null, new Color(30, 140, 150));

        UserSticker userSticker = new UserSticker();
        userSticker.setUser(student);
        userSticker.setSticker(owned);
        userStickers.save(userSticker);

        RedemptionCode code = new RedemptionCode();
        code.setCode("TESTE1234");
        code.setSticker(toClaim);
        code.setIsOneTimeUse(false);
        redemptionCodes.save(code);
    }

    private Sticker sticker(String name, Event event, Color color) {
        Sticker sticker = new Sticker();
        sticker.setName(name);
        sticker.setDescription("Adesivo de exemplo.");
        sticker.setImageUrl(image(ImageKind.STICKER, 500, 500, color));
        sticker.setOriginEvent(event);
        return stickers.save(sticker);
    }

    private void seedWhatsAppGroups() {
        for (CourseType course : new CourseType[]{CourseType.CIENCIAS_DA_COMPUTACAO, CourseType.ENGENHARIA_DA_COMPUTACAO}) {
            WhatsAppGroup group = new WhatsAppGroup();
            group.setCourse(course);
            group.setEntryYear(LocalDateTime.now().getYear() - 1);
            group.setWhatsappLink("https://chat.whatsapp.com/exemplo");
            whatsAppGroups.save(group);
        }
    }

    private void seedForm() {
        OptionSet set = new OptionSet();
        set.setSlug("turnos");
        set.setName("Turnos");
        optionSets.save(set);

        String[][] options = {{"manha", "Manhã"}, {"tarde", "Tarde"}};
        for (int i = 0; i < options.length; i++) {
            FormOption option = new FormOption();
            option.setOptionSet(set);
            option.setCode(options[i][0]);
            option.setLabel(options[i][1]);
            option.setDisplayOrder(i + 1);
            formOptions.save(option);
        }

        Form form = new Form();
        form.setSlug("formulario-exemplo");
        form.setName("Inscrição de exemplo");
        form.setDescription("Formulário aberto para testar respostas.");
        form.setStatus(FormStatus.OPEN);
        forms.save(form);

        question(form, "motivo", "Por que você quer participar?", QuestionType.LONG_TEXT, null, 1);
        question(form, "turno", "Qual turno você prefere?", QuestionType.SINGLE_CHOICE, set, 2);
        question(form, "curriculo", "Anexe um currículo (opcional)", QuestionType.FILE, null, 3);
    }

    private void question(Form form, String code, String prompt, QuestionType type, OptionSet set, int order) {
        FormQuestion question = new FormQuestion();
        question.setForm(form);
        question.setCode(code);
        question.setPrompt(prompt);
        question.setType(type);
        question.setOptionSet(set);
        question.setRequired(type != QuestionType.FILE);
        question.setDisplayOrder(order);
        formQuestions.save(question);
    }

    private String image(ImageKind kind, int width, int height, Color color) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(color);
        graphics.fillRect(0, 0, width, height);
        graphics.setColor(color.brighter());
        graphics.fillOval(width / 2 - height / 4, height / 4, height / 2, height / 2);
        graphics.dispose();

        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", bytes);
            return store(kind, bytes.toByteArray(), "exemplo.png", "image/png");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String store(FileKind kind, byte[] content, String filename, String contentType) {
        return fileStorage.store(new UploadRequest(kind, content, filename, contentType)).url();
    }

    /** Um PDF de uma página, montado à mão para não depender de biblioteca. */
    private static byte[] pdf() {
        String text = "BT /F1 24 Tf 72 720 Td (Prova de exemplo) Tj ET";
        String[] objects = {
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R"
                        + " /Resources << /Font << /F1 5 0 R >> >> >>",
                "<< /Length " + text.length() + " >>\nstream\n" + text + "\nendstream",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"
        };
        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        StringBuilder xref = new StringBuilder("xref\n0 " + (objects.length + 1) + "\n0000000000 65535 f \n");
        for (int i = 0; i < objects.length; i++) {
            xref.append(String.format("%010d 00000 n \n", pdf.length()));
            pdf.append(i + 1).append(" 0 obj\n").append(objects[i]).append("\nendobj\n");
        }
        int start = pdf.length();
        pdf.append(xref)
                .append("trailer\n<< /Size ").append(objects.length + 1).append(" /Root 1 0 R >>\n")
                .append("startxref\n").append(start).append("\n%%EOF\n");
        return pdf.toString().getBytes(StandardCharsets.US_ASCII);
    }
}
