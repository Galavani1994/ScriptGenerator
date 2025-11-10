package org.example;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

public class IranSqlGenerator {

    public static void generateIranSql(String filePath, String dbName, int countryId, int startProvinceId, int startCityId, List<Map<String, Object>> provinces) throws IOException {

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath, false))) {
            writer.write("SET IDENTITY_INSERT " + dbName + ".APP_LOCATION ON;\n\n");

            // کشور ایران
            /*writer.write("INSERT INTO " + dbName + ".APP_LOCATION (id, createddate, ip, updateddate, code, description, hierarchy_code, latitude, longitude,\n" +
                    "                               title, type_id, createdby, updatedby, parent_id, latin_name) VALUES\n");
            writer.write(String.format("(%d, SYSDATETIME(), '127.0.0.1', SYSDATETIME(), 'IR', N'جمهوری اسلامی ایران در جنوب غرب آسیا با پایتخت تهران.', %d, NULL, NULL, N'ایران', 2, 1, 1, 1, 'Iran');\n\n",
                    countryId, countryId));*/

            int provinceId = startProvinceId;
            int cityId = startCityId;

            for (Map<String, Object> province : provinces) {
                String provinceName = (String) province.get("province");
                @SuppressWarnings("unchecked")
                List<String> cities = (List<String>) province.get("cities");

                // استان
                writer.write(String.format(
                        "INSERT INTO %s.APP_LOCATION (id, createddate, ip, updateddate, code, description, hierarchy_code, latitude, longitude,\n" +
                                "                               title, type_id, createdby, updatedby, parent_id, latin_name) VALUES\n" +
                                "(%d, SYSDATETIME(), '127.0.0.1', SYSDATETIME(), 'IR-%02d', N'استان %s', %d, NULL, NULL, N'%s', 3, 1, 1, %d, '%s');\n\n",
                        dbName, provinceId, (provinceId - startProvinceId + 1), provinceName, provinceId, provinceName, countryId, provinceName));

                // شهرهای استان
                for (String city : cities) {
                    writer.write(String.format(
                            "INSERT INTO %s.APP_LOCATION (id, createddate, ip, updateddate, code, description, hierarchy_code, latitude, longitude,\n" +
                                    "                               title, type_id, createdby, updatedby, parent_id, latin_name) VALUES\n" +
                                    "(%d, SYSDATETIME(), '127.0.0.1', SYSDATETIME(), 'IR-%02d-%d', N'شهر %s', %d, NULL, NULL, N'%s', 4, 1, 1, %d, '%s');\n",
                            dbName, cityId, (provinceId - startProvinceId + 1), cityId, city, cityId, city, provinceId, city));
                    cityId++;
                }

                provinceId++;
                writer.write("\n");
            }

            writer.write("SET IDENTITY_INSERT " + dbName + ".APP_LOCATION OFF;\n");
        }
    }

    public static void generateIranSqlFromJson(String filePath,
                                               String jsonPath,
                                               String dbName,
                                               int countryId,
                                               int startProvinceId,
                                               int startCityId) throws IOException {

        // خواندن فایل JSON
        ObjectMapper mapper = new ObjectMapper();
        List<Map<String, Object>> provinces = mapper.readValue(
                Paths.get(jsonPath).toFile(),
                new TypeReference<List<Map<String, Object>>>() {}
        );

        // استفاده از متد قبلی برای تولید SQL
        IranSqlGenerator.generateIranSql(filePath, dbName, countryId, startProvinceId, startCityId, provinces);
    }

    public static void main(String[] args) {
        try {
            String jsonFilePath = "ASIA.json"; // مسیر فایل JSON
            String sqlFilePath = "ASIA.sql";                     // مسیر فایل خروجی
            generateIranSqlFromJson(sqlFilePath, jsonFilePath, "base", 113, 5000, 5100);

            System.out.println("فایل SQL با موفقیت ساخته شد!");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
