package com.example.psa.dto.applicant;   // use the same package your controller imports

import com.example.psa.dto.applicantShared.EducationItem;
import com.example.psa.dto.applicantShared.JobPostingOption;
import com.example.psa.dto.applicantShared.WorkHistoryItem;
import com.example.psa.entity.*;
import com.example.psa.enums.AddressType;
import com.example.psa.enums.ApplicationStatus;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

public record ApplicationFormResponse(
        ApplicationStatus status,
        Personal personal,
        Info info,
        Contact contact,
        String coverLetter,
        List<WorkHistoryItem> workHistory,
        List<EducationItem> education
) {
    public static ApplicationFormResponse from(People p, Application app) {
        PeopleAddress address = p.getAddresses().stream()
                .filter(a -> a.getAddressType() == AddressType.PRESENT)
                .findFirst().orElse(null);

        return new ApplicationFormResponse(
                app.getStatus(),
                new Personal(p.getFirstName(), p.getMiddleName(), p.getLastName(), p.getNameExt()),
                new Info(JobPostingOption.from(app.getJobPosting()), app.isPreviouslyEmployed(),
                        app.getPreviousEmploymentDetails()),
                Contact.from(p, address),
                app.getCoverLetter(),
                p.getWorkHistories().stream()
                        .sorted(Comparator.comparing(PeopleWorkHistory::getStartDate, Comparator.reverseOrder()))
                        .map(WorkHistoryItem::from).toList(),
                p.getEducation().stream()
                        .sorted(Comparator.comparing(PeopleEducation::getYearFrom, Comparator.reverseOrder()))
                        .map(EducationItem::from).toList()
        );
    }

    public record Personal(String firstName, String middleName, String lastName, String nameExt) {}

    public record Info(JobPostingOption posting, boolean previouslyEmployed,
                       String previousEmploymentDetails) {}

    public record Contact(String houseNum, String street, String subdivision, String barangay,
                          String cityMunicipality, String province, String postalCode,
                          String email, String contactNumber, String altEmail,
                          String altContactNumber, String onlineReferences) {

        // a person with no address row has a null address, so every address field is null
        static Contact from(People p, PeopleAddress a) {
            Function<Function<PeopleAddress, String>, String> addr = f -> a == null ? null : f.apply(a);
            return new Contact(
                    addr.apply(PeopleAddress::getHouseNum), addr.apply(PeopleAddress::getStreet),
                    addr.apply(PeopleAddress::getSubdivision), addr.apply(PeopleAddress::getBarangay),
                    addr.apply(PeopleAddress::getCityMunicipality), addr.apply(PeopleAddress::getProvince),
                    addr.apply(PeopleAddress::getPostalCode),
                    p.getEmail(), p.getPhoneNum(), p.getAltEmail(),
                    p.getTelephoneNum(), p.getOnlineReferences());
        }
    }
}