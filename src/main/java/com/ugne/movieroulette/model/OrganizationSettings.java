package com.ugne.movieroulette.model;

import jakarta.persistence.*;

@Entity
@Table(name = "organization_settings")
public class OrganizationSettings {

    @Id
    @Column(name = "organization_id")
    private Long organizationId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "organization_id")
    private Organization organization;

    @Column(name = "genre_points", nullable = false)
    private int genrePoints = 2;

    @Column(name = "mood_points", nullable = false)
    private int moodPoints = 3;

    public OrganizationSettings() {
    }

    public OrganizationSettings(Organization organization) {
        this.organization = organization;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public Organization getOrganization() {
        return organization;
    }

    public int getGenrePoints() {
        return genrePoints;
    }

    public void setGenrePoints(int genrePoints) {
        this.genrePoints = genrePoints;
    }

    public int getMoodPoints() {
        return moodPoints;
    }

    public void setMoodPoints(int moodPoints) {
        this.moodPoints = moodPoints;
    }
}
