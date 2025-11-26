package com.petshopmanagementsystem.Pet.shop.management.system.controller;

import com.petshopmanagementsystem.Pet.shop.management.system.model.Pet;
import com.petshopmanagementsystem.Pet.shop.management.system.model.Owner;  // ✅ ADD THIS IMPORT
import com.petshopmanagementsystem.Pet.shop.management.system.service.petService;
import com.petshopmanagementsystem.Pet.shop.management.system.service.ownerService;  // ✅ ADD THIS IMPORT
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/api/app")
@CrossOrigin(origins = "http://localhost:3000")  // ✅ ADD CORS if needed
public class petController {

    @Autowired
    private petService petService;

    @Autowired
    private ownerService ownerService;  // ✅ ADD THIS

    @PostMapping("/addPet")
    public ResponseEntity<?> addPet(@RequestBody Pet pet) {
        try {
            // ✅ Validate and fetch owner
            if (pet.getOwner() == null || pet.getOwner().getOwner_id() == 0) {
                return new ResponseEntity<>("Owner is required", HttpStatus.BAD_REQUEST);
            }

            Owner owner = ownerService.findOwnerById(pet.getOwner().getOwner_id());
            if (owner == null) {
                return new ResponseEntity<>("Owner not found with ID: " + pet.getOwner().getOwner_id(),
                        HttpStatus.NOT_FOUND);
            }

            // ✅ Set the complete owner object
            pet.setOwner(owner);

            // ✅ Set registration date if not provided
            if (pet.getRegisterd_date() == null) {
                pet.setRegisterd_date(new Date());
            }

            Pet savedPet = petService.savePet(pet);
            return new ResponseEntity<>(savedPet, HttpStatus.CREATED);

        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>("Failed to add pet: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/getPets")
    public ResponseEntity<List<Pet>> getAllPets() {
        try {
            List<Pet> pets = petService.findAllPets();
            return new ResponseEntity<>(pets, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/getPet/{id}")
    public ResponseEntity<?> getPetById(@PathVariable int id) {
        try {
            Pet pet = petService.findPetById(id);
            if (pet == null) {
                return new ResponseEntity<>("Pet not found", HttpStatus.NOT_FOUND);
            }
            return new ResponseEntity<>(pet, HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>("Error fetching pet", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PutMapping("/updatePet")
    public ResponseEntity<?> updatePet(@RequestBody Pet pet) {
        try {
            // ✅ Check if pet exists
            Pet existingPet = petService.findPetById(pet.getPet_id());
            if (existingPet == null) {
                return new ResponseEntity<>("Pet not found", HttpStatus.NOT_FOUND);
            }

            // ✅ Validate and fetch owner
            if (pet.getOwner() == null || pet.getOwner().getOwner_id() == 0) {
                return new ResponseEntity<>("Owner is required", HttpStatus.BAD_REQUEST);
            }

            Owner owner = ownerService.findOwnerById(pet.getOwner().getOwner_id());
            if (owner == null) {
                return new ResponseEntity<>("Owner not found with ID: " + pet.getOwner().getOwner_id(),
                        HttpStatus.NOT_FOUND);
            }

            // ✅ Update fields
            existingPet.setPet_name(pet.getPet_name());
            existingPet.setSpecies(pet.getSpecies());
            existingPet.setBreed(pet.getBreed());
            existingPet.setAge(pet.getAge());
            existingPet.setGender(pet.getGender());
            existingPet.setOwner(owner);  // ✅ Set complete owner object

            Pet updatedPet = petService.updatePet(existingPet);
            return new ResponseEntity<>(updatedPet, HttpStatus.OK);

        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>("Failed to update pet: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @DeleteMapping("/deletePet/{id}")
    public ResponseEntity<String> deletePet(@PathVariable int id) {
        try {
            Pet pet = petService.findPetById(id);
            if (pet == null) {
                return new ResponseEntity<>("Pet not found", HttpStatus.NOT_FOUND);
            }
            petService.deletePet(id);
            return new ResponseEntity<>("Pet deleted successfully", HttpStatus.OK);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>("Failed to delete pet: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}