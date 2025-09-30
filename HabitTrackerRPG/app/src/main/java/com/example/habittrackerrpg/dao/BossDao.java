package com.example.habittrackerrpg.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.habittrackerrpg.models.Boss;

import java.util.List;

@Dao
public interface BossDao {
    
    @Query("SELECT * FROM bosses WHERE userId = :userId LIMIT 1")
    Boss getBossByUserId(String userId);
    
    @Query("SELECT * FROM bosses WHERE userId = :userId AND isDefeated = 0 LIMIT 1")
    Boss getCurrentBossForUser(String userId);
    
    
    @Insert
    void insertBoss(Boss boss);
    
    @Update
    void updateBoss(Boss boss);
    
    @Query("DELETE FROM bosses WHERE userId = :userId")
    void deleteBossByUserId(String userId);
    
    @Query("SELECT COUNT(*) FROM bosses WHERE userId = :userId AND isDefeated = 1")
    int getDefeatedBossesCountForUser(String userId);
}
