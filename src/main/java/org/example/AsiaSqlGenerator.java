package org.example;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

public class AsiaSqlGenerator {

    /**
     * تولید SQL برای یک کشور آسیایی
     * و بازگرداندن آخرین آیدی‌های استفاده شده برای استان و شهر
     */
    public static int[] generateCountrySql(
            String filePath,
            String dbName,
            int countryId,
            String countryCode,
            String countryLatinName,
            int startProvinceId,
            int startCityId,
            List<Map<String, Object>> provincesData) throws IOException {

        int provinceId = startProvinceId;
        int cityId = startCityId;
        int provinceIndex = 1;

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath, true))) { // append=true
            writer.write("-- ===============================================\n");
            writer.write("-- GENERATED SQL FOR: " + countryLatinName.toUpperCase() + "\n");
            writer.write("-- Country ID: " + countryId + " | Code: " + countryCode + "\n");
            writer.write("-- ===============================================\n\n");
            writer.write("SET IDENTITY_INSERT " + dbName + ".APP_LOCATION ON;\n");
            writer.write("GO\n\n");

            for (Map<String, Object> provinceEntry : provincesData) {
                String provinceNameFa = extractProvinceName((String) provinceEntry.get("province"));
                String provinceNameEn = extractEnglishName((String) provinceEntry.get("province"));

                @SuppressWarnings("unchecked")
                List<String> cities = (List<String>) provinceEntry.get("cities");

                // --- INSERT استان ---
                writer.write(String.format(
                        "INSERT INTO %s.APP_LOCATION (id, createddate, ip, updateddate, code, description, hierarchy_code, latitude, longitude,\n" +
                                "                               title, type_id, createdby, updatedby, parent_id, latin_name) VALUES\n" +
                                "(%d, SYSDATETIME(), '127.0.0.1', SYSDATETIME(), '%s-%02d', N'استان %s', %d, NULL, NULL, N'%s', 3, 1, 1, %d, '%s');\n\n",
                        dbName,
                        provinceId,
                        countryCode, provinceIndex,
                        provinceNameFa,
                        provinceId,
                        provinceNameFa,
                        countryId,
                        provinceNameEn
                ));

                // --- INSERT شهرها ---
                int cityIndex = 1;
                for (String city : cities) {
                    String cityEn = extractEnglishName(city);
                    writer.write(String.format(
                            "INSERT INTO %s.APP_LOCATION (id, createddate, ip, updateddate, code, description, hierarchy_code, latitude, longitude,\n" +
                                    "                               title, type_id, createdby, updatedby, parent_id, latin_name) VALUES\n" +
                                    "(%d, SYSDATETIME(), '127.0.0.1', SYSDATETIME(), '%s-%02d-%02d', N'شهر %s', %d%02d, NULL, NULL, N'%s', 4, 1, 1, %d, '%s');\n",
                            dbName,
                            cityId,
                            countryCode, provinceIndex, cityIndex,
                            city,
                            provinceId, cityIndex,
                            city,
                            provinceId,
                            cityEn
                    ));
                    cityId++;
                    cityIndex++;
                }

                writer.write("GO\n\n");
                provinceId++;
                provinceIndex++;
            }

            writer.write("SET IDENTITY_INSERT " + dbName + ".APP_LOCATION OFF;\n");
            writer.write("GO\n\n");
        }

        return new int[]{provinceId, cityId};
    }

    // استخراج نام فارسی قبل از پرانتز
    private static String extractProvinceName(String full) {
        int idx = full.indexOf('(');
        return idx == -1 ? full.trim() : full.substring(0, idx).trim();
    }

    // استخراج نام انگلیسی داخل پرانتز
    private static String extractEnglishName(String full) {
        int start = full.indexOf('(');
        int end = full.indexOf(')');
        if (start != -1 && end != -1 && end > start + 1) {
            return full.substring(start + 1, end).trim();
        }
        return full.trim();
    }

    /**
     * خواندن JSON و تولید SQL برای همه کشورها
     */
    public static void generateFromJson(
            String sqlOutputPath,
            String jsonInputPath,
            String dbName) throws IOException {

        ObjectMapper mapper = new ObjectMapper();
        List<Map<String, Object>> countries = mapper.readValue(
                Paths.get(jsonInputPath).toFile(),
                new TypeReference<List<Map<String, Object>>>() {}
        );

        if (countries.isEmpty()) {
            System.out.println("هیچ کشوری در JSON پیدا نشد!");
            return;
        }

        // کانتر سراسری برای جلوگیری از تداخل آیدی‌ها
        int globalProvinceId = 9100;
        int globalCityId = 9200;

        // پاک کردن فایل قبل از append
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(sqlOutputPath, false))) {
            writer.write(""); // خالی کردن فایل
        }

        for (Map<String, Object> country : countries) {
            int countryId = (int) country.get("id");
            String countryName = (String) country.get("country");

            /*String code = extractEnglishName(countryName).length() == 2
                    ? extractEnglishName(countryName).toUpperCase()
                    : countryName.split(" ")[1].substring(1,3).toUpperCase();*/
            String code = country.get("code").toString();

            String latinName = extractEnglishName(countryName);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> provinces = (List<Map<String, Object>>) country.get("provinces");

            int[] nextIds = generateCountrySql(
                    sqlOutputPath,
                    dbName,
                    countryId,
                    code,
                    latinName,
                    globalProvinceId,
                    globalCityId,
                    provinces
            );

            globalProvinceId = nextIds[0];
            globalCityId = nextIds[1];

            System.out.println("فایل SQL برای " + latinName + " با موفقیت ساخته شد → " + sqlOutputPath);
        }
    }

    // ====================== MAIN ======================
    public static void main(String[] args) {
        try {
            String jsonPath = "EUROP.json";
            String sqlPath = "EUROP_INSERT.sql";
            generateFromJson(sqlPath, jsonPath, "base");

        } catch (IOException e) {
            System.err.println("خطا در تولید فایل SQL:");
            e.printStackTrace();
        }
    }
}
