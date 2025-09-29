package com.example.habittrackerrpg.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.habittrackerrpg.models.Boss;

import java.util.List;

@Dao
public interface BossDao {
    
    @Query("SELECT * FROM bosses WHERE level = :level LIMIT 1")
    Boss getBossByLevel(int level);
    
    @Query("SELECT * FROM bosses WHERE isDefeated = 0 ORDER BY level ASC LIMIT 1")
    Boss getCurrentBoss();
    
    @Query("SELECT * FROM bosses ORDER BY level ASC")
    List<Boss> getAllBosses();
    
    @Insert
    void insertBoss(Boss boss);
    
    @Update
    void updateBoss(Boss boss);
    
    @Query("DELETE FROM bosses WHERE level = :level")
    void deleteBossByLevel(int level);
    
    @Query("SELECT COUNT(*) FROM bosses WHERE isDefeated = 1")
    int getDefeatedBossesCount();
}
