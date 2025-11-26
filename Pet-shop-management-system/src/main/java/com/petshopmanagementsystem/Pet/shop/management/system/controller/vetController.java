package com.petshopmanagementsystem.Pet.shop.management.system.controller;

import com.petshopmanagementsystem.Pet.shop.management.system.model.Vet;
import com.petshopmanagementsystem.Pet.shop.management.system.service.VetAvailabilityService;
import com.petshopmanagementsystem.Pet.shop.management.system.service.vetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/app")
@CrossOrigin(origins = "http://localhost:3000")
public class vetController {

    @Autowired
    private vetService vetService;

    @GetMapping("/getVets")
    public List<Vet> getVets(){
        return vetService.getAllVets();
    }

    @Autowired
    private VetAvailabilityService vetAvailabilityService;

    @GetMapping("/getVet/{id}")
    public Vet getVetById(@PathVariable int id){
        return vetService.getVetById(id);
    }

    @PostMapping("/addVet")
    public Vet addVet(@RequestBody Vet vet){
        return vetService.addVet(vet);
    }

    @PutMapping("/updateVet")
    public Vet updateVet(@RequestBody Vet vet){
        return vetService.updateVet(vet);
    }

    @DeleteMapping("/deleteVet/{id}")
    public void deleteVet(@PathVariable int id){
        vetService.deleteVetById(id);
        System.out.println("Delete Vet Success..");
    }
    @GetMapping("/updateVetAvailability/{id}")
    public ResponseEntity<String> updateVetAvailability(@PathVariable int id) {
        try {
            vetAvailabilityService.updateVetAvailability(id);
            return ResponseEntity.ok("Vet availability updated successfully");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to update vet availability: " + e.getMessage());
        }
    }

    @GetMapping("/updateAllVetsAvailability")
    public ResponseEntity<String> updateAllVetsAvailability() {
        try {
            vetAvailabilityService.updateAllVetsAvailability();
            return ResponseEntity.ok("All vets' availability updated successfully");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to update availability: " + e.getMessage());
        }
    }


}
