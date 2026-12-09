package com.unilus.livestocktraceability.utils.sync;

import com.unilus.livestocktraceability.data.local.entity.Animal;

public class ConflictResolver {

    /**
     * Resolve conflict between local and remote data
     * Strategy: Last-write-wins based on timestamp
     */
    public Animal resolveAnimalConflict(Animal local, Animal remote) {
        if (local.getLastModified() > remote.getLastModified()) {
            return local; // Local is newer
        } else {
            return remote; // Remote is newer
        }
    }

    /**
     * Merge strategy for specific fields
     */
    public Animal mergeAnimals(Animal local, Animal remote) {
        Animal merged = new Animal(local.getAnimalId(), local.getRegistrationDate());

        // Always prefer non-null values for critical ID fields
        merged.setNfcTagId(local.getNfcTagId() != null ? local.getNfcTagId() : remote.getNfcTagId());
        merged.setLocalName(local.getLocalName() != null ? local.getLocalName() : remote.getLocalName());

        // Use timestamp for alterable fields
        if (local.getLastModified() > remote.getLastModified()) {
            merged.setOwnerId(local.getOwnerId());
            merged.setOwnerName(local.getOwnerName());
            merged.setCurrentLocation(local.getCurrentLocation());
            merged.setSpecies(local.getSpecies());
            // ... copy other fields from local
        } else {
            merged.setOwnerId(remote.getOwnerId());
            merged.setOwnerName(remote.getOwnerName());
            merged.setCurrentLocation(remote.getCurrentLocation());
            merged.setSpecies(remote.getSpecies());
            // ... copy other fields from remote
        }

        merged.setLastModified(Math.max(local.getLastModified(), remote.getLastModified()));

        return merged;
    }
}
