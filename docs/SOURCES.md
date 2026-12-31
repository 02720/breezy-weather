# Weather sources

This is a user-end guide to weather sources available in Breezy Weather. If you are a developer looking to add a new source in Breezy Weather, have a look at [contributing](../CONTRIBUTING.md). Unless otherwise mentioned, **the information below is valid assuming you’re using the latest version of Breezy Weather**.

By default, when you add a location manually, Breezy Weather will auto-suggest your national weather source if we have support for it, and combine it with other secondary weather sources for missing features. When we don’t have support for your national weather source, we suggest **Open-Meteo** which is the only free and open source weather source on this list, and probably also the most privacy-friendly.

Below, you can find details about the support and implementation status for features on each weather source. Note that no forecast above 7 days is reliable, so you should not decide based on the highest number of days available.

## Summary
| Country/Territory                  | Source                                                                                            | Supported features                                                                   |
|------------------------------------|---------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------|
| 🌐 Worldwide                       | [Open-Meteo](#open-meteo)                                                                         | Forecast, Current, Air quality, Pollen, Search                                       |
| 🌐 Worldwide                       | [AccuWeather](#accuweather) 🔓                                                                    | Forecast, Current, Air quality, Pollen, Nowcasting, Alerts, Normals, Search, Address |
| 🌐 Worldwide                       | [Android](#android)                                                                               | Address                                                                              |
| 🌐 Worldwide                       | [GeoNames](#geonames) 🔐                                                                          | Search                                                                               |
| 🌐 Worldwide                       | [FOSS Public Alert Server](#foss-public-alert-server)                                             | Alerts                                                                               |
| 🌐 Worldwide                       | [NCEI](#national-centers-for-environmental-information)                                           | Normals                                                                              |
| 🌐 Worldwide                       | [Nominatim](#nominatim)                                                                           | Address                                                                              |
| 🌐 Worldwide                       | [OpenWeather](#openweather) 🔓                                                                    | Forecast, Current, Air quality                                                       |
| 🌐 Worldwide                       | [Pirate Weather](#pirate-weather) 🔐                                                              | Forecast, Current, Nowcasting, Alerts                                                |
| 🌐 Worldwide                       | [和风天气](#和风天气) 🔐                                                                          | Forecast, Current, Air quality, Nowcasting, Alerts                                   |
| 🌐 Worldwide                       | [中科星图](#中科星图) 🔐                                                                          | Forecast, Current, Air quality (CN), Alerts (CN)                                    |
| 🌐 Worldwide                       | [最美天气](#最美天气)                                                                             | Forecast, Current, Air quality (CN), Alerts (CN), Address, Search                   |
| 🌐 Worldwide                       | [伏羲天气](#伏羲天气)                                                                           | Forecast                                                                           |
| 🌐 Worldwide                       | [相风科技](#相风科技)                                                                           | Forecast                                                                           |
| 🌐 Worldwide                       | [EW4ALL](#ew4all)                                                                             | Forecast                                                                           |
| 🌐 Worldwide                       | [Tianji Weather](#tianji-weather)                                                                 | Forecast                                                                           |
| 🌐 Worldwide                       | [MSN Weather](#msn-weather)                                                                       | Forecast, Current, Nowcasting, Alerts                                                |
| 🌐 Worldwide                       | [WMO Severe Weather](#wmo-severe-weather)                                                         | Alerts                                                                               |
| 🇦🇽 Åland Islands                 | [FMI](#finnish-meteorological-institute)                                                          | Forecast, Current, Air quality, Alerts, Normals                                      |
| 🌐 Worldwide                     | [Infoplaza](#infoplaza) 🔐                                                                        | Forecast, Current, Nowcasting                                                        |
| 🇦🇩 Andorra                       | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇦🇹 Austria                       | [GeoSphere Austria](#geosphere-austria)                                                           | Forecast, Air quality, Nowcasting, Alerts                                            |
| 🇧🇩 Bangladesh                    | [BMD](#bangladesh-meteorological-department)                                                      | Forecast, Address                                                                    |
| 🇧🇯 Benin                         | [ClimWeb](#climweb)                                                                               | Alerts, Normals                                                                      |
| 🇧🇫 Burkina Faso                  | [ClimWeb](#climweb)                                                                               | Alerts                                                                               |
| 🇧🇮 Burundi                       | [ClimWeb](#climweb)                                                                               | Alerts                                                                               |
| 🇨🇦 Canada                        | [ECCC](#environment-and-climate-change-canada)                                                    | Forecast, Current, Alerts, Normals, Address                                          |
| 🇹🇩 Chad                          | [ClimWeb](#climweb)                                                                               | Alerts, Normals                                                                      |
| 🇨🇳 China                         | [Caiyun](#caiyun) 🔐                                                                               | Forecast, Current, Air quality, Nowcasting, Alerts                               |
| 🇨🇳 China                         | [China](#china)                                                                                   | Forecast, Current, Air quality, Nowcasting, Alerts, Address                          |
| 🇨🇳 China                         | [中国气象数据网](#中国气象数据网) 🔓                                                              | Forecast, Current, Alerts                                                        |
| 🇨🇳 China                         | [墨迹天气](#墨迹天气)                                                                             | Forecast, Current, Air quality, Address, Search                                      |
| 🇨🇳 China                         | [高德地图 (Amap)](#高德地图-amap) 🔐                                                              | Search                                                                               |
| 🇨🇾 Cyprus                        | [Cyprus Department of Meteorology](#cyprus-department-of-meteorology)                             | Current                                                                              |
| 🇨🇩 Democratic Republic of Congo  | [ClimWeb](#climweb)                                                                               | Alerts                                                                               |
| 🇩🇰 Denmark                       | [DMI](#danmarks-meteorologiske-institut)                                                          | Forecast, Alerts, Address                                                            |
| 🇪🇪 Estonia                       | [Ilmateenistus](#ilmateenistus)                                                                   | Forecast, Address                                                                    |
| 🇪🇪 Estonia                       | [EKUK](#ekuk)                                                                                     | Air quality, Pollen (later this year)                                                |
| 🇪🇹 Ethiopia                      | [ClimWeb](#climweb)                                                                               | Alerts, Normals                                                                      |
| 🇫🇰 Falkland Is.                  | [Met Office](#met-office) 🔐                                                                      | Forecast, Address                                                                    |
| 🇫🇴 Faroe Is.                     | [DMI](#danmarks-meteorologiske-institut)                                                          | Forecast, Alerts, Address                                                            |
| 🇫🇮 Finland                       | [FMI](#finnish-meteorological-institute)                                                          | Forecast, Current, Air quality, Alerts, Normals                                      |
| 🇫🇷 France                        | [Météo-France](#météo-france)                                                                     | Forecast, Current, Nowcasting, Alerts, Normals, Address                              |
| 🇫🇷 France                        | [Atmo France](#atmo-france)                                                                       | Pollen                                                                               |
| 🇫🇷 France                        | [Recosanté](#recosanté)                                                                           | Pollen                                                                               |
| 🇫🇷 France (Auvergne-Rhône-Alpes) | [Atmo Auvergne-Rhône-Alpes](#atmo)                                                                | Air Quality                                                                          |
| 🇫🇷 France (Grand Est)            | [ATMO GrandEst](#atmo)                                                                            | Air Quality                                                                          |
| 🇫🇷 France (Hauts-de-France)      | [Atmo Hauts-de-France](#atmo)                                                                     | Air Quality                                                                          |
| 🇫🇷 France (PACA)                 | [AtmoSud](#atmo)                                                                                  | Air Quality                                                                          |
| 🇬🇫 French Guiana                 | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇵🇫 French Polynesia              | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇬🇲 Gambia                        | [ClimWeb](#climweb)                                                                               | Alerts                                                                               |
| 🇩🇪 Germany                       | [Bright Sky](#bright-sky)                                                                         | Forecast, Current, Nowcasting, Alerts                                                |
| 🇬🇭 Ghana                         | [ClimWeb](#climweb)                                                                               | Alerts                                                                               |
| 🇬🇮 Gibraltar                     | [Met Office](#met-office) 🔐                                                                      | Forecast, Address                                                                    |
| 🇬🇱 Greenland                     | [DMI](#danmarks-meteorologiske-institut)                                                          | Forecast, Alerts, Address                                                            |
| 🇬🇵 Guadeloupe                    | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇬🇺 Guam                          | [NWS](#national-weather-service)                                                                  | Forecast, Current, Alerts, Address                                                   |
| 🇬🇬 Guernsey                      | [Met Office](#met-office) 🔐                                                                      | Forecast, Address                                                                    |
| 🇬🇼 Guinea-Bissau                 | [ClimWeb](#climweb)                                                                               | Alerts                                                                               |
| 🇭🇰 Hong Kong                     | [HKO](#hong-kong-observatory)                                                                     | Forecast, Current, Alerts, Normals, Address                                          |
| 🇭🇰 Hong Kong                     | [EPD](#environmental-protection-department)                                                       | Air quality                                                                          |
| 🇮🇸 Iceland                       | [Veðurstofa Íslands](#veðurstofa-íslands)                                                         | Forecast, Current, Alerts, Address                                                   |
| 🇮🇳 India                         | [IMD](#india-meteorological-department)                                                           | Forecast                                                                             |
| 🇮🇩 Indonesia                     | [BMKG](#bmkg)                                                                                     | Forecast, Current, Air quality, Alerts, Address                                      |
| 🇮🇪 Ireland                       | [MET Éireann](#met-éireann)                                                                       | Forecast, Alerts, Address                                                            |
| 🇮🇲 Isle of Man                   | [Met Office](#met-office) 🔐                                                                      | Forecast, Address                                                                    |
| 🇮🇱 Israel                        | [IMS](#israel-meteorological-service)                                                             | Forecast, Current, Alerts, Address                                                   |
| 🇮🇹 Italy                         | [Meteo AM](#servizio-meteo-am)                                                                    | Forecast, Current, Address                                                           |
| 🇯🇵 Japan                         | [JMA](#japan-meteorological-agency)                                                               | Forecast, Current, Alerts, Normals, Address                                          |
| 🇯🇪 Jersey                        | [Met Office](#met-office) 🔐                                                                      | Forecast, Address                                                                    |
| 🇱🇻 Latvia                        | [LVĢMC](#lvģmc)                                                                                   | Forecast, Current, Air quality, Address                                              |
| 🇱🇹 Lithuania                     | [LHMT](#lhmt)                                                                                     | Forecast, Current, Alerts, Address                                                   |
| 🇱🇺 Luxembourg                    | [MeteoLux](#meteolux)                                                                             | Forecast, Current, Alerts, Address                                                   |
| 🇲🇴 Macao                         | [SMG](#serviços-meteorológicos-e-geofísicos)                                                      | Forecast, Current, Air quality, Alerts, Normals                                      |
| 🇲🇼 Malawi                        | [ClimWeb](#climweb)                                                                               | Alerts, Normals                                                                      |
| 🇲🇱 Mali                          | [ClimWeb](#climweb)                                                                               | Alerts                                                                               |
| 🇲🇶 Martinique                    | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇾🇹 Mayotte                       | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇲🇨 Monaco                        | [Météo-France](#météo-france)                                                                     | Forecast, Normals, Address                                                           |
| 🇲🇳 Mongolia                      | [NAMEM](#namem)                                                                                   | Forecast, Current, Air quality, Normals, Address                                     |
| 🇳🇨 New Caledonia                 | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇳🇨 Netherlands                   | [Koninklijk Nederlands Meteorologisch Instituut](#koninklijk-nederlands-meteorologisch-instituut) | Forecast, Alert, Normals, Address                                                    |
| 🇳🇪 Niger                         | [ClimWeb](#climweb)                                                                               | Alerts, Normals                                                                      |
| 🇲🇵 Northern Mariana Is.          | [NWS](#national-weather-service)                                                                  | Forecast, Current, Alerts, Address                                                   |
| 🇳🇴 Norway                        | [MET Norway](#met-norway)                                                                         | Forecast, Nowcasting, Air quality, Alerts                                            |
| 🇵🇭 Philippines                   | [PAGASA](#pagasa)                                                                                 | Forecast, Current                                                                    |
| 🇵🇹 Portugal                      | [IPMA](#instituto-português-do-mar-e-da-atmosfera)                                                | Forecast, Alerts, Address                                                            |
| 🇵🇷 Puerto Rico                   | [NWS](#national-weather-service)                                                                  | Forecast, Current, Alerts, Address                                                   |
| 🇷🇪 Réunion                       | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇸🇲 San Marino                    | [Meteo AM](#servizio-meteo-am)                                                                    | Forecast, Current, Address                                                           |
| 🇸🇨 Seychelles                    | [ClimWeb](#climweb)                                                                               | Alerts, Normals                                                                      |
| 🇸🇸 South Sudan                   | [ClimWeb](#climweb)                                                                               | Alerts                                                                               |
| 🇪🇸 Spain                         | [AEMET](#aemet) 🔐                                                                                | Forecast, Current, Normals                                                           |
| 🇧🇱 St. Barthélemy                | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇲🇫 St. Martin                    | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇵🇲 St. Pierre &amp; Miquelon     | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇸🇩 Sudan                         | [ClimWeb](#climweb)                                                                               | Alerts                                                                               |
| 🇸🇯 Svalbard &amp; Jan Mayen      | [MET Norway](#met-norway)                                                                         | Forecast, Alerts                                                                     |
| 🇸🇪 Sweden                        | [SMHI](#smhi)                                                                                     | Forecast                                                                             |
| 🇹🇼 Taiwan                        | [CWA](#central-weather-administration) 🔐                                                         | Forecast, Current, Air quality, Alerts, Normals, Address                             |
| 🇹🇼 Taiwan                        | [NCDR](#national-center-for-disaster-reduction)                                                   | Alerts                                                                               |
| 🇹🇼 Taiwan                        | [NLSC](#national-land-survey-and-mapping-center)                                                  | Address                                                                              |
| 🇹🇬 Togo                          | [ClimWeb](#climweb)                                                                               | Alerts                                                                               |
| 🇹🇷 Türkiye                       | [MGM](#meteoroloji-genel-müdürlüğü)                                                               | Forecast, Current, Alerts, Normals, Address                                          |
| 🇬🇧 United Kingdom                | [Met Office](#met-office) 🔐                                                                      | Forecast, Address                                                                    |
| 🇺🇸 United States                 | [NWS](#national-weather-service)                                                                  | Forecast, Current, Alerts, Address                                                   |
| 🇻🇮 U.S. Virgin Is.               | [NWS](#national-weather-service)                                                                  | Forecast, Current, Alerts, Address                                                   |
| 🇻🇦 Vatican City                  | [Meteo AM](#servizio-meteo-am)                                                                    | Forecast, Current, Address                                                           |
| 🇼🇫 Wallis &amp; Futuna           | [Météo-France](#météo-france)                                                                     | Forecast, Alert, Normals, Address                                                    |
| 🇿🇼 Zimbabwe                      | [ClimWeb](#climweb)                                                                               | Alerts                                                                               |

## Worldwide sources

### Open-Meteo
**[Open-Meteo](https://open-meteo.com/)** is a weather data provider based in Bürglen, Switzerland. It is the only free and open source weather source on this list, and probably also the most privacy-friendly. When we don’t support your national weather source, we suggest using **Open-Meteo** as your primary weather source.

| Feature                        | Detail                                                              |
|--------------------------------|---------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide (some features may not be available for all locations) |
| 📆 **Daily forecast**          | Up to 15 days                                                       |
| ⏱️ **Hourly forecast**         | Up to 16 days                                                       |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**    |
| 😶‍🌫️ **Air quality**         | Available                                                           |
| 🤧 **Pollen**                  | Available in Europe, based on Copernicus data (details below)       |
| ☔ **Precipitation nowcasting** | Available (works best in Europe at the moment)                      |
| ⚠️ **Alerts**                  | Not available                                                       |
| 📊 **Normals**                 | Not available                                                       |
| 🧭 **Address lookup**          | Not available                                                       |

<details><summary><h4>Details of available data from Open-Meteo</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ✅         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ❌         | Ceiling           | ❌         |
</details>

<details><summary><h4>Details of available pollens from Open-Meteo</h4></summary>

| Pollen     |
|------------|
| Alder      |
| Birch      |
| Olive tree |
| Grass      |
| Mugwort    |
| Ragweed    |
</details>

### AccuWeather
> 🔐 **This source requires an API key.** Breezy Weather comes with a pre-bundled API key. However, you may also configure your own API key. [Register here](https://developer.accuweather.com/)

**[AccuWeather](https://www.accuweather.com/)** is a commercial weather data provider based in State College, Pennsylvania, United States.

| Feature                        | Detail                                                                                                |
|--------------------------------|-------------------------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide (some features may not be available for all locations)                                   |
| 📆 **Daily forecast**          | Up to 15 days                                                                                         |
| ⏱️ **Hourly forecast**         | Up to 10 days                                                                                         |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**                                      |
| 😶‍🌫️ **Air quality**         | Available                                                                                             |
| 🤧 **Pollen**                  | Available in U.S. (48 contiguous states only), Canada, and Europe for: Tree, Grass, Ragweed, and Mold |
| ☔ **Precipitation nowcasting** | Available                                                                                             |
| ⚠️ **Alerts**                  | Available                                                                                             |
| 📊 **Normals**                 | Available                                                                                             |
| 🧭 **Address lookup**          | Available                                                                                             |

<details><summary><h4>Details of available data from AccuWeather</h4></summary>

| Data                      | Available   | Data              | Available |
|---------------------------|-------------|-------------------|-----------|
| Weather Condition         | ✅           | Humidity          | ✅         |
| Temperature               | ✅           | Dew Point         | ✅         |
| Precipitation             | ✅ (RSI)     | UV Index          | ✅         |
| Precipitation Probability | ✅ (TRSI)    | Sunshine Duration | ✅         |
| Precipitation Duration    | ✅ (RSI)     | Cloud Cover       | ✅         |
| Wind                      | ✅           | Visibility        | ✅         |
| Pressure                  | ✅ (Current) | Ceiling           | ✅         |
</details>

### OpenWeather
> 🔐 **This source requires an API key.** Breezy Weather comes with a pre-bundled API key. However, it is often rate-limited, so you may want to configure your own API key instead. [Register here](https://home.openweathermap.org/users/sign_up). Pick up the regular free API, not the One Call API which require payment info and is incompatible with Breezy Weather.

**[OpenWeather](https://openweathermap.org/)** is a weather data provider based in London, United Kingdom.

| Feature                        | Detail                                                              |
|--------------------------------|---------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide (some features may not be available for all locations) |
| 📆 **Daily forecast**          | Up to 5 days                                                        |
| ⏱️ **Hourly forecast**         | Up to 5 days                                                        |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**    |
| 😶‍🌫️ **Air quality**         | Available                                                           |
| 🤧 **Pollen**                  | Not available                                                       |
| ☔ **Precipitation nowcasting** | Not available                                                       |
| ⚠️ **Alerts**                  | Not available                                                       |
| 📊 **Normals**                 | Not available                                                       |
| 🧭 **Address lookup**          | Not available                                                       |

<details><summary><h4>Details of available data from OpenWeather</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅ (RS)    | UV Index          | ❌         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Pirate Weather
> 🔐 **This source requires an API key.** [Register here](https://pirate-weather.apiable.io/)

**[Pirate Weather](https://pirateweather.net/)** is a weather data provider based in Ontario, Canada. It serves as a drop-in replacement for Dark Sky API, which was shut down on March 31, 2023.

| Feature                        | Detail                                                              |
|--------------------------------|---------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide (some features may not be available for all locations) |
| 📆 **Daily forecast**          | Up to 8 days                                                        |
| ⏱️ **Hourly forecast**         | Up to 7 days                                                        |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**    |
| 😶‍🌫️ **Air quality**         | Not available                                                       |
| 🤧 **Pollen**                  | Not available                                                       |
| ☔ **Precipitation nowcasting** | Available                                                           |
| ⚠️ **Alerts**                  | Available                                                           |
| 📊 **Normals**                 | Not available                                                       |
| 🧭 **Address lookup**          | Not available                                                       |

<details><summary><h4>Details of available data from Pirate Weather</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅ (RSI)   | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### 和风天气
> 🔐 **This source requires an API key (or JWT credentials) and a personal API host.** [Register here](https://dev.qweather.com/)

**和风天气 ([QWeather](https://www.qweather.com/))** is a commercial weather data provider based in China. It offers worldwide multi-model blended forecasts, air quality, officially issued weather alerts, and minutely precipitation nowcasting for China.

Authentication can use either an API Key (`X-QW-Api-Key` header) or JWT (`Authorization: Bearer` header, Ed25519-signed). JWT is recommended: from 2027-02-01 QWeather limits API Key requests to 1000/day, while JWT has no limit. See [QWeather authentication docs](https://dev.qweather.com/docs/configuration/authentication/).

| Feature                        | Detail                                                              |
|--------------------------------|---------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide (minutely precipitation is China-only)                 |
| 📆 **Daily forecast**          | Up to 10 days                                                       |
| ⏱️ **Hourly forecast**         | Up to 10 days                                                       |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**    |
| 😶‍🌫️ **Air quality**         | Available                                                           |
| 🤧 **Pollen**                  | Not available                                                       |
| ☔ **Precipitation nowcasting** | Available (China only)                                              |
| ⚠️ **Alerts**                  | Available                                                           |
| 📊 **Normals**                 | Not available                                                       |
| 🧭 **Address lookup**          | Not available                                                       |

<details><summary><h4>Details of available data from 和风天气</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### 中科星图
> 🔐 **This source requires a token.** [Register here](https://datacloud.geovisearth.com/)

**[中科星图 (Geovis Earth Data Cloud)](https://datacloud.geovisearth.com/)** is a commercial meteorological data cloud operated by Geovis Earth (星图云开放平台), a Chinese company. It offers worldwide forecasts, and China-only air quality from monitoring stations and official China Meteorological Administration weather alerts.

Authentication uses a personal token passed as a query parameter. The API serves GCJ-02 ("Mars") coordinates, which Breezy Weather converts from the standard WGS-84 coordinates it stores. Note: in August 2026, the China (`cn/`) products were observed to serve data even for invalid tokens, while the global (`global/`) products do validate the token and require one authorized for global coverage.

| Feature                        | Detail                                                              |
|--------------------------------|---------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide (air quality and alerts are China-only)                 |
| 📆 **Daily forecast**          | Up to 15 days                                                       |
| ⏱️ **Hourly forecast**         | Up to 5 days in China, 3.4 days elsewhere                           |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**    |
| 😶‍🌫️ **Air quality**         | Available (China only)                                              |
| 🤧 **Pollen**                  | Not available                                                       |
| ☔ **Precipitation nowcasting** | Not available                                                       |
| ⚠️ **Alerts**                  | Available (China only)                                              |
| 📊 **Normals**                 | Not available                                                       |
| 🧭 **Address lookup**          | Not available                                                       |

<details><summary><h4>Details of available data from 中科星图</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Infoplaza
> 🔐 **This source requires an API key.** [Register here](https://account.infoplaza.com/login), then [create your API key here](https://developer.infoplaza.com/apikeys)

**[Infoplaza](https://infoplaza.com/)** is a weather data provider based in Houten, Utrecht, The Netherlands. They provide data to apps like Weeronline, Weerplaza, Buienalarm, Meteovista, Drops and Meteox.

| Feature                        | Detail                                                              |
|--------------------------------|---------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide (some features may not be available for all locations) |
| 📆 **Daily forecast**          | Up to 15 days                                                       |
| ⏱️ **Hourly forecast**         | Up to 7 days                                                        |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**    |
| 😶‍🌫️ **Air quality**             | Not available                                                       |
| 🤧 **Pollen**                  | Not available                                                       |
| ☔ **Precipitation nowcasting** | Available                                                           |
| ⚠️ **Alerts**                  | Not available                                                       |
| 📊 **Normals**                 | Available                                                           |
| 🧭 **Address lookup**          | Not available                                                       |

<details><summary><h4>Details of available data from Infoplaza</h4></summary>

| Data                      | Available  | Data              | Available    |
|---------------------------|------------|-------------------|--------------|
| Weather Condition         | ✅         | Humidity          | ✅           |
| Temperature               | ✅         | Dew Point         | ✅           |
| Precipitation             | ✅         | UV Index          | ✅           |
| Precipitation Probability | ✅         | Sunshine Duration | ❌           |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅           |
| Wind                      | ✅         | Visibility        | ✅           |
| Pressure                  | ✅         | Ceiling           | ❌           |
</details>

### MSN Weather
**[MSN Weather](https://www.msn.cn/zh-cn/weather)** is a weather service operated by Microsoft. Data comes from the same public interfaces powering the MSN Weather website (msn.cn) and the Windows taskbar weather, so no API key is required. The upstream weather provider varies by country (Foreca in many countries, 中国天气网 in China, etc.).

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide                                                     |
| 📆 **Daily forecast**          | Up to 10 days, split into half-days (daytime / nighttime)        |
| ⏱️ **Hourly forecast**         | Up to 10 days                                                    |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Not available                                                    |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Available: minute-level radar-based precipitation rates for the next ~3 hours, in 4-minute steps (resampled to 5-minute intervals) |
| ⚠️ **Alerts**                  | Available (coverage varies by country)                           |
| 📊 **Normals**                 | Not available                                                    |
| 🧭 **Address lookup**          | Not available                                                    |

<details><summary><h4>Details of available data from MSN Weather</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅ (RS)    | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Tianji Weather

**[Tianji Weather](https://www.tjweather.com/)** (天机气象) is a weather service operated by the Chinese Academy of Sciences, providing global forecasts from several Tianji AI weather models.

| Feature                        | Detail                                                              |
|--------------------------------|---------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide                                                       |
| 📆 **Daily forecast**          | Up to 10 to 15 days (computed from hourly data)                     |
| ⏱️ **Hourly forecast**         | Up to 10 to 15 days depending on the selected model                 |
| ▶️ **Current observation**     | Not available                                                       |
| 😶‍🌫️ **Air quality**             | Not available                                                       |
| 🤧 **Pollen**                  | Not available                                                       |
| ☔ **Precipitation nowcasting** | Not available                                                       |
| ⚠️ **Alerts**                  | Not available                                                       |
| 📊 **Normals**                 | Not available                                                       |
| 🧭 **Address lookup**          | Not available                                                       |

The forecast model can be chosen per location in the per-location settings, in the
same order as the [official website model selector](https://www.tjweather.com/vis/):
- **KM-Fusion** (公里级融合, default): 10-day forecast
- **T2-Early**: 10-day forecast
- **T2**: 10-day forecast
- **T1-AI**: 15-day forecast
- **T1H-AI**: 15-day forecast
- **IFS**: 10-day forecast
- **GFS**: 10-day forecast
- **GSM**: 11-day forecast
- **ICON**: 7-day forecast
- **GEM**: 10-day forecast

Humidity is available for KM-Fusion, T2-Early, T2, GSM, ICON and GEM, matching
the factors served by the official site.

<details><summary><h4>Details of available data from Tianji Weather</h4></summary>

| Data                      | Available  | Data              | Available    |
|---------------------------|------------|-------------------|--------------|
| Weather Condition         | ❌         | Humidity          | ✅ (KM-Fusion, T2-Early, T2, GSM, ICON, GEM) |
| Temperature               | ✅         | Dew Point         | ❌           |
| Precipitation             | ✅         | UV Index          | ❌           |
| Precipitation Probability | ❌         | Sunshine Duration | ❌           |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌           |
| Wind                      | ✅         | Visibility        | ❌           |
| Pressure                  | ❌         | Ceiling           | ❌           |
</details>

### 伏羲天气

**[伏羲天气](https://fuxi-ai.cn/visual/weather)** is the visualization platform of the FuXi weather large model project (Fudan University / Shanghai AI Laboratory). Breezy Weather uses the medium-range model **伏羲中期 (FuXi-C88)**, which provides a worldwide hourly forecast of up to 15 days, from the public interfaces of the website. No API key required.

| Feature                        | Detail                                       |
|--------------------------------|----------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide                                |
| 📆 **Daily forecast**          | Up to 15 days (computed from hourly data)    |
| ⏱️ **Hourly forecast**         | Up to 15 days                                |
| ▶️ **Current observation**     | Not available                                |
| 😶‍🌫️ **Air quality**             | Not available                                |
| 🤧 **Pollen**                  | Not available                                |
| ☔ **Precipitation nowcasting** | Not available                                |
| ⚠️ **Alerts**                  | Not available                                |
| 📊 **Normals**                 | Not available                                |
| 🧭 **Address lookup**          | Not available                                |

<details><summary><h4>Details of available data from 伏羲天气</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ❌         | Humidity          | ❌         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ❌         | Ceiling           | ❌         |
</details>

### EW4ALL

**[EW4ALL](http://ew4all.wmc-bj.net/EW4ALL/predictions)** (Cloud-based Early Warning Supporting System) is a platform of the China Meteorological Administration supporting the WMO "Early Warnings for All" initiative. Breezy Weather reuses its public point query interfaces, with a choice of three models in the source settings: **CMA-NDFS** (5 km intelligent grid, hourly for the first 3 days then 3-hourly, up to 10 days), **CMA-GFS** (global assimilation and forecast model, 3-hourly, up to 10 days) and **风清AI** (AI model, 6-hourly, up to 15 days, precipitation up to 10 days, without humidity). The forecast is worldwide and the series is linearly interpolated to an hourly forecast. No API key is required.

Model runs are tracked per element by the API, and the precipitation rasters are usually published some time after the temperature and wind ones, so each element is queried with its own latest run.

| Feature                        | Detail                                          |
|--------------------------------|-------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide                                   |
| 📆 **Daily forecast**          | Up to 15 days with 风清AI (computed from hourly data) |
| ⏱️ **Hourly forecast**         | Up to 10 days (CMA-NDFS / CMA-GFS) or 15 days (风清AI) |
| ▶️ **Current observation**     | Not available                                   |
| 😶‍🌫️ **Air quality**             | Not available                                   |
| 🤧 **Pollen**                  | Not available                                   |
| ☔ **Precipitation nowcasting** | Not available                                   |
| ⚠️ **Alerts**                  | Not available                                   |
| 📊 **Normals**                 | Not available                                   |
| 🧭 **Address lookup**          | Not available                                   |

<details><summary><h4>Details of available data from EW4ALL</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ❌         | Humidity          | ✅ (CMA-NDFS / CMA-GFS) |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅ (up to 10 days with 风清AI) | UV Index | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ❌         | Ceiling           | ❌         |
</details>

### 相风科技

**[相风科技 (Fengwu)](https://fengwuai.com/simple-query)** is the query platform of Fengwu Technology, giving access to the medium-range AI weather model **FengWu-GHR-9km (风乌)**. The forecast is worldwide with a 3-hour time step; Breezy Weather linearly interpolates it to an hourly series. No API key is required, which limits the horizon to about 7 days. An optional personal API key (see the source settings) extends it to the full length of the model run, up to 15 days.

| Feature                        | Detail                                          |
|--------------------------------|-------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide                                   |
| 📆 **Daily forecast**          | Up to 15 days with an API key (computed from hourly data) |
| ⏱️ **Hourly forecast**         | Up to 15 days with an API key                   |
| ▶️ **Current observation**     | Not available                                   |
| 😶‍🌫️ **Air quality**             | Not available                                   |
| 🤧 **Pollen**                  | Not available                                   |
| ☔ **Precipitation nowcasting** | Not available                                   |
| ⚠️ **Alerts**                  | Not available                                   |
| 📊 **Normals**                 | Not available                                   |
| 🧭 **Address lookup**          | Not available                                   |

<details><summary><h4>Details of available data from 相风科技</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ❌         | Humidity          | ❌         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ❌         | Ceiling           | ❌         |
</details>

## National sources
Unless otherwise specified, features in the following sources will only work for the intended countries and territories.

### AEMET

> 🔐 **This source requires an API key.** [Register here](https://opendata.aemet.es/centrodedescargas/inicio)

**[Agencia Estatal de Meteorología](https://www.aemet.es/)** (AEMET) is the official meteorological service of Spain.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇪🇸 Spain                                                       |
| 📆 **Daily forecast**          | Up to 7 days                                                     |
| ⏱️ **Hourly forecast**         | Up to 2 days                                                     |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Not available                                                    |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Not available                                                    |
| 📊 **Normals**                 | Available                                                        |
| 🧭 **Address lookup**          | Not available                                                    |

<details><summary><h4>Details of available data from AEMET</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Bangladesh Meteorological Department

**[Bangladesh Meteorological Department](https://live6.bmd.gov.bd/)** (BMD) is the official meteorological service of Bangladesh.

| Feature                        | Detail                                        |
|--------------------------------|-----------------------------------------------|
| 🗺️ **Coverage**               | 🇧🇩 Bangladesh                               |
| 📆 **Daily forecast**          | Up to 10 days                                 |
| ⏱️ **Hourly forecast**         | Up to 4 days                                  |
| ▶️ **Current observation**     | Not available: will show hourly forecast data |
| 😶‍🌫️ **Air quality**         | Not available                                 |
| 🤧 **Pollen**                  | Not available                                 |
| ☔ **Precipitation nowcasting** | Not available                                 |
| ⚠️ **Alerts**                  | Not available                                 |
| 📊 **Normals**                 | Not available                                 |
| 🧭 **Address lookup**          | Available                                     |

<details><summary><h4>Details of available data from BMD</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ❌         | Ceiling           | ❌         |
</details>

### BMKG

**[Badan Meteorologi, Klimatologi, dan Geofisika](https://www.bmkg.go.id/)** (BMKG) is the official meteorological service of Indonesia.

| Feature                        | Detail                                                                          |
|--------------------------------|---------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇮🇩 Indonesia                                                                  |
| 📆 **Daily forecast**          | Up to 9 days                                                                    |
| ⏱️ **Hourly forecast**         | Up to 9 days                                                                    |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**                |
| 😶‍🌫️ **Air quality**         | Available: current observation of PM2.5                                         |
| 🤧 **Pollen**                  | Not available                                                                   |
| ☔ **Precipitation nowcasting** | Not available                                                                   |
| ⚠️ **Alerts**                  | Available in Indonesian; Impact Based Forecast alerts also available in English |
| 📊 **Normals**                 | Not available                                                                   |
| 🧭 **Address lookup**          | Available                                                                       |

<details><summary><h4>Details of available data from BMKG</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ❌         | Ceiling           | ❌         |
</details>

### Bright Sky
**[Bright Sky](https://brightsky.dev/)** is a JSON API provider of open weather data from the [Deutsche Wetterdienst](https://www.dwd.de/) (DWD), the official meteorological service of Germany.

| Feature                         | Detail                                                           |
|---------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**                 | 🇩🇪 Germany                                                       |
| 📆 **Daily forecast**           | Up to 10 days                                                    |
| ⏱️ **Hourly forecast**           | Up to 10 days                                                    |
| ▶️ **Current observation**       | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**              | Not available                                                    |
| 🤧 **Pollen**                   | Not available                                                    |
| ☔ **Precipitation nowcasting** | Available from v6.2.3                                            |
| ⚠️ **Alerts**                   | Available in both English and German                             |
| 📊 **Normals**                  | Not available                                                    |
| 🧭 **Address lookup**           | Not available                                                    |

<details><summary><h4>Details of available data from Bright Sky</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ✅         | Sunshine Duration | ✅         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Central Weather Administration
> 🔐 **This source requires an API key.** [Register here](https://opendata.cwa.gov.tw/)

**[Central Weather Administration](https://www.cwa.gov.tw/)** (CWA) is the official meteorological service of Taiwan.

| Feature                        | Detail                                                                                         |
|--------------------------------|------------------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇹🇼 Taiwan                                                                                    |
| 📆 **Daily forecast**          | Up to 7 days                                                                                   |
| ⏱️ **Hourly forecast**         | Up to 4 days                                                                                   |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**                               |
| 😶‍🌫️ **Air quality**         | Available: current observation from the [Ministry of Environment](https://airtw.moenv.gov.tw/) |
| 🤧 **Pollen**                  | Not available                                                                                  |
| ☔ **Precipitation nowcasting** | Not available                                                                                  |
| ⚠️ **Alerts**                  | Partial coverage only: use [NCDR](#national-center-for-disaster-reduction) for full coverage   |
| 📊 **Normals**                 | Available                                                                                      |
| 🧭 **Address lookup**          | Available                                                                                      |

<details><summary><h4>Details of available data from CWA</h4></summary>

| Data                      | Available   | Data              | Available |
|---------------------------|-------------|-------------------|-----------|
| Weather Condition         | ✅           | Humidity          | ✅         |
| Temperature               | ✅           | Dew Point         | ✅         |
| Precipitation             | ❌           | UV Index          | ✅ (Daily) |
| Precipitation Probability | ✅ (4 days)  | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌           | Cloud Cover       | ❌         |
| Wind                      | ✅           | Visibility        | ❌         |
| Pressure                  | ✅ (Current) | Ceiling           | ❌         |
</details>

### Caiyun
This source provides weather data from ColorfulClouds (彩云天气). A free token is required to use it, which is available for free from [彩云天气](https://caiyunapp.com/) (registration requires a phone number).

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇨🇳 China                                                       |
| 📆 **Daily forecast**          | Up to 15 days (including yesterday)                              |
| ⏱️ **Hourly forecast**         | Up to 15 days                                                    |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Available: current observation + daily forecast                  |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Available (2 hours)                                              |
| ⚠️ **Alerts**                  | Available (requires a token with alert permission)               |
| 📊 **Normals**                 | Not available                                                    |
| 🧭 **Address lookup**          | Not available                                                    |

<details><summary><h4>Details of available data from Caiyun source</h4></summary>

| Data                      | Available | Data              | Available   |
|---------------------------|-----------|-------------------|-------------|
| Weather Condition         | ✅         | Humidity          | ✅ (Current) |
| Temperature               | ✅         | Dew Point         | ✅ (Current) |
| Precipitation             | ✅         | UV Index          | ✅ (Daily)   |
| Precipitation Probability | ✅         | Sunshine Duration | ❌           |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅           |
| Wind                      | ✅         | Visibility        | ✅           |
| Pressure                  | ✅         | Ceiling           | ❌           |
</details>

### China
This source aggregates data from Beijing Meteorological Service, ColorfulClouds (Caiyun) and CNEMC.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇨🇳 China                                                       |
| 📆 **Daily forecast**          | Up to 15 days                                                    |
| ⏱️ **Hourly forecast**         | Up to 1 day                                                      |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Available: current observation                                   |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Available                                                        |
| ⚠️ **Alerts**                  | Available                                                        |
| 📊 **Normals**                 | Not available                                                    |
| 🧭 **Address lookup**          | Available                                                        |

<details><summary><h4>Details of available data from China source</h4></summary>

| Data                      | Available | Data              | Available   |
|---------------------------|-----------|-------------------|-------------|
| Weather Condition         | ✅         | Humidity          | ✅ (Current) |
| Temperature               | ✅         | Dew Point         | ✅ (Current) |
| Precipitation             | ❌         | UV Index          | ❌           |
| Precipitation Probability | ✅ (Daily) | Sunshine Duration | ❌           |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌           |
| Wind                      | ✅         | Visibility        | ✅ (Current) |
| Pressure                  | ❌         | Ceiling           | ❌           |
</details>

### 中国气象数据网

**[中国气象数据网](https://data.cma.cn/)** (China Meteorological Data Service Center) is the official open data portal of the China Meteorological Administration, operated by the National Meteorological Information Center. Data is retrieved from the same free public interfaces powering its gridded GIS display page, so values match the website: gridded live analysis and gridded GOWFS forecast at the exact coordinates, and alerts selected by administrative region.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇨🇳 China                                                       |
| 📆 **Daily forecast**          | Up to 16 days, split into half-days (daytime / nighttime)        |
| ⏱️ **Hourly forecast**         | Up to 10 days (hourly for the first 24 hours, then linearly interpolated from the 3-hourly data) |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Not available                                                    |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Available (official CMA warnings, filtered by administrative region) |
| 📊 **Normals**                 | Not available                                                    |
| 🧭 **Address lookup**          | Not available                                                    |

<details><summary><h4>Details of available data from 中国气象数据网</h4></summary>

| Data                      | Available | Data              | Available                  |
|---------------------------|-----------|-------------------|----------------------------|
| Weather Condition         | ✅         | Humidity          | ✅ (Current, Hourly)        |
| Temperature               | ✅         | Dew Point         | ❌                          |
| Precipitation             | ✅ (Hourly) | UV Index          | ❌                          |
| Precipitation Probability | ❌         | Sunshine Duration | ❌                          |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅ (Current, Hourly)        |
| Wind                      | ✅         | Visibility        | ✅ (Current, Hourly)        |
| Pressure                  | ❌         | Ceiling           | ❌                          |
</details>

### 墨迹天气

**[墨迹天气 (Moji Weather)](https://www.moji.com/)** is a Chinese weather service. Breezy Weather reuses the public interfaces of its official website to fetch current conditions, a 25-hour hourly forecast, a 16-day day/night forecast, current pollutant concentrations, city search and reverse geocoding. No API key is required. The website interface is an internal endpoint rather than an official developer API, and coordinate queries are only served inside China.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇨🇳 China (incl. Hong Kong, Macau, Taiwan)                       |
| 📆 **Daily forecast**          | Up to 16 days, split into half-days (daytime / nighttime)        |
| ⏱️ **Hourly forecast**         | 25 hours                                                         |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Available: current observation (pollutant concentrations only)   |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Not available                                                    |
| 📊 **Normals**                 | Not available                                                    |
| 🧭 **Address lookup**          | Available (city search and reverse geocoding)                   |

<details><summary><h4>Details of available data from 墨迹天气</h4></summary>

| Data                      | Available   | Data              | Available                    |
|---------------------------|-------------|-------------------|------------------------------|
| Weather Condition         | ✅           | Humidity          | ✅ (Current, Hourly, Daily)  |
| Temperature               | ✅           | Dew Point         | ✅ (Current, Hourly)         |
| Precipitation             | ✅ (Hourly)  | UV Index          | ✅                            |
| Precipitation Probability | ✅           | Sunshine Duration | ❌                            |
| Precipitation Duration    | ❌           | Cloud Cover       | ✅                            |
| Wind                      | ✅           | Visibility        | ✅ (Current, Hourly)         |
| Pressure                  | ✅           | Ceiling           | ❌                            |
</details>

### 最美天气

**[最美天气 (ZuiMei Weather)](https://www.zuimeitianqi.com/)** is a Chinese weather service. Breezy Weather reuses the public interfaces of its website to fetch current conditions, up to 360 hours of hourly forecast, a 17-day day/night forecast (the API returns yesterday as its first entry), current pollutant concentrations and hourly PM2.5, active alerts, city search and reverse geocoding. No account or API key is required. The endpoints are internal rather than an official developer API. Forecast and current conditions are available worldwide; air quality and alerts are populated for Chinese territory.

| Feature                        | Detail                                                                                                  |
|--------------------------------|---------------------------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🌐 Worldwide (forecast, current, address); 🇨🇳 China incl. Hong Kong, Macau, Taiwan (air quality, alerts) |
| 📆 **Daily forecast**          | Up to 17 entries including yesterday, split into half-days (daytime / nighttime)                        |
| ⏱️ **Hourly forecast**         | Up to 360 hours (15 days)                                                                               |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**                                        |
| 😶‍🌫️ **Air quality**         | Available for China: current pollutant concentrations and hourly PM2.5                                  |
| 🤧 **Pollen**                  | Not available                                                                                           |
| ☔ **Precipitation nowcasting** | Not available                                                                                           |
| ⚠️ **Alerts**                  | Available for China                                                                                     |
| 📊 **Normals**                 | Not available                                                                                           |
| 🧭 **Address lookup**          | Available (city search and reverse geocoding)                                                          |

<details><summary><h4>Details of available data from 最美天气</h4></summary>

| Data                      | Available              | Data              | Available                    |
|---------------------------|------------------------|-------------------|------------------------------|
| Weather Condition         | ✅                      | Humidity          | ✅ (Current, Hourly, Daily)  |
| Temperature               | ✅                      | Dew Point         | ✅ (Hourly)                  |
| Precipitation             | ✅ (Hourly, Daily)      | UV Index          | ✅ (Current, Hourly, Daily)  |
| Precipitation Probability | ✅ (Hourly, Daily)      | Sunshine Duration | ❌                            |
| Precipitation Duration    | ❌                      | Cloud Cover       | ✅ (Current, Hourly, Daily)  |
| Wind                      | ✅ (Current, Hourly, Daily) | Visibility    | ✅ (Current, Hourly, Daily)  |
| Pressure                  | ✅ (Current, Hourly, Daily) | Ceiling       | ❌                            |
</details>

### Cyprus Department of Meteorology
**[Cyprus Department of Meteorology](https://www.moa.gov.cy/moa/dm/dm.nsf/home_en/home_en?openform)** (CyDoM) is the official meteorological service of Cyprus.

| Feature                         | Detail                                                              |
|---------------------------------|---------------------------------------------------------------------|
| 🗺️ **Coverage**                 | 🇨🇾 Cyprus                                                           |
| 📆 **Daily forecast**           | Not available, *may be added in the future*                         |
| ⏱️ **Hourly forecast**           | Not available, *may be added in the future with 3 hour granularity* |
| ▶️ **Current observation**       | Available: can complement another source as a **Current Source**    |
| 😶‍🌫️ **Air quality**              | Not available                                                       |
| 🤧 **Pollen**                   | Not available                                                       |
| ☔ **Precipitation nowcasting** | Not available                                                       |
| ⚠️ **Alerts**                   | Not available                                                       |
| 📊 **Normals**                  | Not available                                                       |
| 🧭 **Address lookup**           | Not available                                                       |

<details><summary><h4>Details of available data from Cyprus Department of Meteorology source</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ❌        | Humidity          | ✅        |
| Temperature               | ✅        | Dew Point         | ✅        |
| Precipitation             | ❌        | UV Index          | ❌        |
| Precipitation Probability | ❌        | Sunshine Duration | ❌        |
| Precipitation Duration    | ❌        | Cloud Cover       | ❌        |
| Wind                      | ✅        | Visibility        | ❌        |
| Pressure                  | ✅        | Ceiling           | ❌        |
</details>

### Danmarks Meteorologiske Institut
**[Danmarks Meteorologiske Institut](https://www.dmi.dk/)** (DMI) is the official meteorological service of Denmark, the Faroe Islands, and Greenland.

| Feature                        | Detail                                                                                                                    |
|--------------------------------|---------------------------------------------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇩🇰 Denmark, 🇫🇴 Faroe Islands, 🇬🇱 Greenland, and 🌐 Worldwide (some features may not be available for all locations) |
| 📆 **Daily forecast**          | Up to 10 days                                                                                                             |
| ⏱️ **Hourly forecast**         | Up to 10 days                                                                                                             |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**                                                          |
| 😶‍🌫️ **Air quality**         | Not available                                                                                                             |
| 🤧 **Pollen**                  | Not available                                                                                                             |
| ☔ **Precipitation nowcasting** | Not available                                                                                                             |
| ⚠️ **Alerts**                  | Available for Denmark                                                                                                     |
| 📊 **Normals**                 | Not available                                                                                                             |
| 🧭 **Address lookup**          | Available                                                                                                                 |

<details><summary><h4>Details of available data from DMI</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Environment and Climate Change Canada
**[Environment and Climate Change Canada](https://www.canada.ca/en/environment-climate-change.html)** is the Canadian governmental department responsible for providing meteorological information, including [daily weather forecast and warnings](https://weather.gc.ca/), to all of Canada.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇨🇦 Canada                                                      |
| 📆 **Daily forecast**          | Up to 6 days                                                     |
| ⏱️ **Hourly forecast**         | Up to 1 day                                                      |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Not available                                                    |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Available                                                        |
| 📊 **Normals**                 | Available                                                        |
| 🧭 **Address lookup**          | Available                                                        |

<details><summary><h4>Details of available data from ECCC</h4></summary>

| Data                      | Available   | Data              | Available   |
|---------------------------|-------------|-------------------|-------------|
| Weather Condition         | ✅           | Humidity          | ✅ (Current) |
| Temperature               | ✅           | Dew Point         | ✅ (Current) |
| Precipitation             | ❌           | UV Index          | ✅           |
| Precipitation Probability | ✅           | Sunshine Duration | ✅           |
| Precipitation Duration    | ❌           | Cloud Cover       | ❌           |
| Wind                      | ✅           | Visibility        | ✅ (Current) |
| Pressure                  | ✅ (Current) | Ceiling           | ❌           |
</details>

### Finnish Meteorological Institute
**[Finnish Meteorological Institute](https://www.ilmatieteenlaitos.fi/)** is the official meteorological service of Finland, and the Åland Islands.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇫🇮 Finland, 🇦🇽 Åland Islands ; air quality for 🌍 Europe     |
| 📆 **Daily forecast**          | Up to 9 days                                                     |
| ⏱️ **Hourly forecast**         | Up to 9 days                                                     |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Up to 4 days                                                     |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Available                                                        |
| 📊 **Normals**                 | Available                                                        |
| 🧭 **Address lookup**          | Not available                                                    |

<details><summary><h4>Details of available data from Finnish Meteorological Institute</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | Current   |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### GeoSphere Austria
**[GeoSphere Austria](https://www.geosphere.at/de)** is the official meteorological service of Austria. It is formed out of the combination of *Zentralanstalt für Meteorologie und Geodynamik* (ZAMG) and *Geologische Bundesanstalt* (GBA) in 2023.

| Feature                        | Detail                                                                                |
|--------------------------------|---------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇦🇹 Austria; air quality and precipitation nowcast for nearby locations in 🌍 Europe |
| 📆 **Daily forecast**          | Up to 2.5 days                                                                        |
| ⏱️ **Hourly forecast**         | Up to 2.5 days                                                                        |
| ▶️ **Current observation**     | Not available: will show hourly forecast data                                         |
| 😶‍🌫️ **Air quality**         | Available for Europe and nearby                                                       |
| 🤧 **Pollen**                  | Not available                                                                         |
| ☔ **Precipitation nowcasting** | Available for Austria and nearby                                                      |
| ⚠️ **Alerts**                  | Available                                                                             |
| 📊 **Normals**                 | 🚧 *(in progress)* 🚧                                                                 |
| 🧭 **Address lookup**          | Not available                                                                         |

<details><summary><h4>Details of available data from Geosphere Austria</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Hong Kong Observatory

**[Hong Kong Observatory](https://www.hko.gov.hk/)** (HKO) is the official meteorological service of Hong Kong.

| Feature                        | Detail                                                                                                                                             |
|--------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇭🇰 Hong Kong                                                                                                                                     |
| 📆 **Daily forecast**          | Up to 9 days                                                                                                                                       |
| ⏱️ **Hourly forecast**         | Up to 9 days                                                                                                                                       |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**                                                                                   |
| 😶‍🌫️ **Air quality**         | Not available: Users can add [EPD](#environmental-protection-department) instead                                                                   |
| 🤧 **Pollen**                  | Not available                                                                                                                                      |
| ☔ **Precipitation nowcasting** | Not available                                                                                                                                      |
| ⚠️ **Alerts**                  | Available in English, Traditional Chinese, and Simplified Chinese. Alert headlines are additionally available in Hindi, Indonesian, and Vietnamese |
| 📊 **Normals**                 | Available                                                                                                                                          |
| 🧭 **Address lookup**          | Available                                                                                                                                          |

<details><summary><h4>Details of available data from HKO</h4></summary>

| Data                      | Available   | Data              | Available   |
|---------------------------|-------------|-------------------|-------------|
| Weather Condition         | ✅           | Humidity          | ✅           |
| Temperature               | ✅           | Dew Point         | ✅           |
| Precipitation             | ❌           | UV Index          | ✅ (Current) |
| Precipitation Probability | ✅ (Daily)   | Sunshine Duration | ❌           |
| Precipitation Duration    | ❌           | Cloud Cover       | ❌           |
| Wind                      | ✅           | Visibility        | ❌           |
| Pressure                  | ✅ (Current) | Ceiling           | ❌           |
</details>

### Ilmateenistus

**[Ilmateeniustus](https://www.ilmateenistus.ee/)** is the official meteorological service of Estonia.

| Feature                        | Detail                                                                         |
|--------------------------------|--------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇪🇪 Estonia                                                                   |
| 📆 **Daily forecast**          | Up to 4 days                                                                   |
| ⏱️ **Hourly forecast**         | Up to 4 days                                                                   |
| ▶️ **Current observation**     | Not available: will show hourly forecast data                                  |
| 😶‍🌫️ **Air quality**         | Not available: Users can add [EKUK](#ekuk) instead                             |
| 🤧 **Pollen**                  | Not available: Users will be able to add [EKUK](#ekuk) instead later this year |
| ☔ **Precipitation nowcasting** | Not available                                                                  |
| ⚠️ **Alerts**                  | Not available                                                                  |
| 📊 **Normals**                 | Not available                                                                  |
| 🧭 **Address lookup**          | Available                                                                      |

<details><summary><h4>Details of available data from Ilmateenistus</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ❌         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### India Meteorological Department

**[India Meteorological Department](https://mausam.imd.gov.in/)** (IMD) is the official meteorological service of India.

| Feature                        | Detail                                                   |
|--------------------------------|----------------------------------------------------------|
| 🗺️ **Coverage**               | 🇮🇳 India                                               |
| 📆 **Daily forecast**          | Up to 10 days                                            |
| ⏱️ **Hourly forecast**         | Up to 10 days                                            |
| ▶️ **Current observation**     | Not available: will show hourly forecast data            |
| 😶‍🌫️ **Air quality**         | Not available                                            |
| 🤧 **Pollen**                  | Not available                                            |
| ☔ **Precipitation nowcasting** | Not available                                            |
| ⚠️ **Alerts**                  | Not available                                            |
| 📊 **Normals**                 | Not available                                            |
| 🧭 **Address lookup**          | Not available                                            |

<details><summary><h4>Details of available data from IMD</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ❌         | Ceiling           | ❌         |
</details>

### Instituto Português do Mar e da Atmosfera

**[Instituto Português do Mar e da Atmosfera](https://www.ipma.pt/)** (IPMA) is the official meteorological service of Portugal.

| Feature                        | Detail                                        |
|--------------------------------|-----------------------------------------------|
| 🗺️ **Coverage**               | 🇵🇹 Portugal                                 |
| 📆 **Daily forecast**          | Up to 10 days                                 |
| ⏱️ **Hourly forecast**         | Up to 5 days                                  |
| ▶️ **Current observation**     | Not available: will show hourly forecast data |
| 😶‍🌫️ **Air quality**         | Not available                                 |
| 🤧 **Pollen**                  | Not available                                 |
| ☔ **Precipitation nowcasting** | Not available                                 |
| ⚠️ **Alerts**                  | Available                                     |
| 📊 **Normals**                 | Not available                                 |
| 🧭 **Address lookup**          | Available                                     |

<details><summary><h4>Details of available data from IPMA</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ❌         | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ❌         | Ceiling           | ❌         |
</details>

### Israel Meteorological Service
**[Israel Meteorological Service](https://ims.gov.il/)** (IMS) is the official meteorological service of Israel.

| Feature                        | Detail                                                                                 |
|--------------------------------|----------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇮🇱 Israel, the West Bank, Gaza Strip                                                 |
| 📆 **Daily forecast**          | Up to 6 days                                                                           |
| ⏱️ **Hourly forecast**         | Up to 6 days                                                                           |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**                       |
| 😶‍🌫️ **Air quality**         | Not available                                                                          |
| 🤧 **Pollen**                  | Not available                                                                          |
| ☔ **Precipitation nowcasting** | Not available                                                                          |
| ⚠️ **Alerts**                  | Available in English and Hebrew. Alert headlines are additionally available in Arabic. |
| 📊 **Normals**                 | Not available                                                                          |
| 🧭 **Address lookup**          | Available                                                                              |

<details><summary><h4>Details of available data from IMS</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ❌         | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ❌         | Ceiling           | ❌         |
</details>

### Japan Meteorological Agency

**[Japan Meteorological Agency](https://www.jma.go.jp/)** (JMA) is the official meteorological service of Japan.

| Feature                        | Detail                                                                                  |
|--------------------------------|-----------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇯🇵 Japan                                                                              |
| 📆 **Daily forecast**          | Up to 7 days                                                                            |
| ⏱️ **Hourly forecast**         | Up to 2 days                                                                            |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**                        |
| 😶‍🌫️ **Air quality**         | Not available                                                                           |
| 🤧 **Pollen**                  | Not available                                                                           |
| ☔ **Precipitation nowcasting** | Not available                                                                           |
| ⚠️ **Alerts**                  | Available in Japanese. Alert headlines are additionally available in multiple languages |
| 📊 **Normals**                 | Available                                                                               |
| 🧭 **Address lookup**          | Available                                                                               |

<details><summary><h4>Details of available data from IPMA</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ❌         | UV Index          | ❌         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Koninklijk Nederlands Meteorologisch Instituut

**[Koninklijk Nederlands Meteorologisch Instituut](https://www.knmi.nl/)** (KNMI) is the official meteorological service of Netherlands.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇯🇵 Netherlands                                                 |
| 📆 **Daily forecast**          | Up to 14 days                                                    |
| ⏱️ **Hourly forecast**         | Up to 2 days                                                     |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Not available                                                    |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Available (no start/end dates)                                   |
| 📊 **Normals**                 | Available                                                        |
| 🧭 **Address lookup**          | Not available                                                    |

<details><summary><h4>Details of available data from KNMI</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ❌         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ❌         | Ceiling           | ❌         |
</details>

### LHMT

**[Lietuvos hidrometeorologijos tarnyba](https://www.meteo.lt/)** (LHMT) is the official meteorological service of Lithuania.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇱🇹 Lithuania                                                   |
| 📆 **Daily forecast**          | Up to 7 days                                                     |
| ⏱️ **Hourly forecast**         | Up to 7 days                                                     |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Not available                                                    |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Available                                                        |
| 📊 **Normals**                 | Not available                                                    |
| 🧭 **Address lookup**          | Available                                                        |

<details><summary><h4>Details of available data from LHMT</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### LVĢMC

**[Latvijas Vides, ģeoloģijas un meteoroloģijas centrs](https://videscentrs.lvgmc.lv/)** (LVĢMC) is the official meteorological service of Latvia.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇱🇻 Latvia                                                      |
| 📆 **Daily forecast**          | Up to 10 days                                                    |
| ⏱️ **Hourly forecast**         | Up to 10 days                                                    |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Available                                                        |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | 🚧 *in progress*                                                 |
| 📊 **Normals**                 | Not available                                                    |
| 🧭 **Address lookup**          | Available                                                        |

<details><summary><h4>Details of available data from LVĢMC</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Met Éireann
**[Met Éireann](https://www.met.ie/)** is the official meteorological service of Ireland.

| Feature                        | Detail                                        |
|--------------------------------|-----------------------------------------------|
| 🗺️ **Coverage**               | 🇮🇪 Ireland                                  |
| 📆 **Daily forecast**          | Up to 6 days                                  |
| ⏱️ **Hourly forecast**         | Up to 6 days                                  |
| ▶️ **Current observation**     | Not available: will show hourly forecast data |
| 😶‍🌫️ **Air quality**         | Not available                                 |
| 🤧 **Pollen**                  | Not available                                 |
| ☔ **Precipitation nowcasting** | Not available                                 |
| ⚠️ **Alerts**                  | Available                                     |
| 📊 **Normals**                 | Not available                                 |
| 🧭 **Address lookup**          | Available                                     |

<details><summary><h4>Details of available data from MET Éireann</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Météo-France
**[Météo-France](https://meteofrance.com/)** is the official meteorological service of France and its overseas territories.

| Feature                        | Detail                                                                                                                                                               |
|--------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇫🇷 France, 🇦🇩 Andorra, 🇲🇨 Monaco and 🌐 Worldwide (some features may not be available for all locations)                                                       |
|                                | _Overseas departments:_ 🇬🇫 French Guiana, 🇬🇵 Guadeloupe, 🇲🇶 Martinique, 🇾🇹 Mayotte, 🇷🇪 Réunion                                                             |
|                                | _Overseas collectivities:_ 🇵🇫 French Polynesia, 🇳🇨 New Caledonia, 🇧🇱 St. Barthélemy, 🇲🇫 St. Martin, 🇵🇲 St. Pierre &amp; Miquelon, 🇼🇫 Wallis &amp; Futuna |
| ▶️ **Current observation**     | Available for Metropolitan France: can complement another source as a **Current Source**                                                                             |
| 📆 **Daily forecast**          | Up to 14 days                                                                                                                                                        |
| ⏱️ **Hourly forecast**         | Up to 15 days                                                                                                                                                        |
| 😶‍🌫️ **Air quality**         | Not available                                                                                                                                                        |
|                                | Users in some regions can add [Atmo sources](#atmo) as a secondary source                                                                                            |
| 🤧 **Pollen**                  | Not available                                                                                                                                                        |
| ☔ **Precipitation nowcasting** | Available for Metropolitan France                                                                                                                                    |
| ⚠️ **Alerts**                  | Available for France and its overseas territories, as well as Andorra                                                                                                |
| 📊 **Normals**                 | Available for France and its overseas territories, as well as Andorra and Monaco                                                                                     |
| 🧭 **Address lookup**          | Available                                                                                                                                                            |

<details><summary><h4>Details of available data from Météo-France</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅ (RS)    | UV Index          | ✅         |
| Precipitation Probability | ✅ (RSI)   | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### MeteoLux

**[MeteoLux](https://www.meteolux.lu/)** is the official meteorological service of Luxembourg. It provides weather alerts in English, French, and German.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇱🇺 Luxembourg                                                  |
| 📆 **Daily forecast**          | Up to 5 days                                                     |
| ⏱️ **Hourly forecast**         | 6-hourly, up to 5 days                                           |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Not available                                                    |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Available in English, French, and German                         |
| 📊 **Normals**                 | Not available                                                    |
| 🧭 **Address lookup**          | Available                                                        |

<details><summary><h4>Details of available data from MeteoLux</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ✅         |
| Precipitation Probability | ❌         | Sunshine Duration | ✅         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ❌         | Ceiling           | ❌         |
</details>

### Meteoroloji Genel Müdürlüğü

**[Meteoroloji Genel Müdürlüğü](https://www.mgm.gov.tr/)** (MGM) is the official meteorological service of Türkiye.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇹🇷 Türkiye                                                     |
| 📆 **Daily forecast**          | Up to 5 days                                                     |
| ⏱️ **Hourly forecast**         | Up to 1.5 days                                                   |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Not available                                                    |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Available                                                        |
| 📊 **Normals**                 | Available                                                        |
| 🧭 **Address lookup**          | Available                                                        |

<details><summary><h4>Details of available data from MGM</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ❌         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### MET Norway
**[Meteorologisk institutt](https://www.met.no/)** (MET Norway) is the official meteorological service of Norway.

| Feature                        | Detail                                                                              |
|--------------------------------|-------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇳🇴 Norway and 🌐 Worldwide (some features may not be available for all locations) |
| 📆 **Daily forecast**          | Up to 10 days                                                                       |
| ⏱️ **Hourly forecast**         | Up to 10 days                                                                       |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**                    |
| 😶‍🌫️ **Air quality**         | Available for Norway                                                                |
| 🤧 **Pollen**                  | Not available                                                                       |
| ☔ **Precipitation nowcasting** | Available for the Nordic region                                                     |
| ⚠️ **Alerts**                  | Available for Norway                                                                |
| 📊 **Normals**                 | Not available                                                                       |
| 🧭 **Address lookup**          | Not available                                                                       |

<details><summary><h4>Details of available data from MET Norway</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Met Office

> 🔐 **This source requires an API key.** [Register here](https://datahub.metoffice.gov.uk/), then in the **Site-Specific** section, subscribe to the **Global Spot** product.

<details><summary>Detailed instructions from <a href="https://github.com/rustyjm">@rustyjm</a></summary>

*Steps may change in case of website changes*

1. Create a MET Office Datahub account
2. Go to **My Subscriptions**
3. In the **Site Specific** section, go to Product Type **Global Spot** and choose **Subscribe**.
4. On the next page, under the free plan option choose **Subscribe**.
5. When prompted, check the box to confirm you have read the terms and conditions and press **Confirm.**
6. On the **Your Details** page, populate the required fields and **Continue**.
7. Copy the provided API key
8. In Breezy Weather, go to Settings > Weather Sources and paste the API key in the section for Met Office (United Kingdom)
9. The Met Office should now work as a source.
</details>

**[Met Office](https://www.metoffice.gov.uk/)** is the official meteorological service of the United Kingdom.

| Feature                        | Detail                                                                                                                 |
|--------------------------------|------------------------------------------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇬🇧 United Kingdom, 🇬🇬 Guernsey, 🇯🇪 Jersey, 🇮🇲 Isle of Man, 🇬🇮 Gibraltar, 🇫🇰 Falkland Is., and 🌐 Worldwide |
| 📆 **Daily forecast**          | Up to 7 days                                                                                                           |
| ⏱️ **Hourly forecast**         | Up to 2 days                                                                                                           |
| ▶️ **Current observation**     | Not available: will show hourly forecast data                                                                          |
| 😶‍🌫️ **Air quality**         | Not available                                                                                                          |
| 🤧 **Pollen**                  | Not available                                                                                                          |
| ☔ **Precipitation nowcasting** | Not available                                                                                                          |
| ⚠️ **Alerts**                  | Not available                                                                                                          |
| 📊 **Normals**                 | Not available                                                                                                          |
| 🧭 **Address lookup**          | Available                                                                                                              |

<details><summary><h4>Details of available data from Met Office</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ✅         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### NAMEM

**[National Agency for Meteorology and Environmental Monitoring](https://www.weather.gov.mn/)** (NAMEM) is the official meteorological service of Mongolia.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇲🇳 Mongolia                                                    |
| 📆 **Daily forecast**          | Up to 5 days                                                     |
| ⏱️ **Hourly forecast**         | Up to 5 days                                                     |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Available for Ulaanbaatar and Erdenet                            |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Not available                                                    |
| 📊 **Normals**                 | Available                                                        |
| 🧭 **Address lookup**          | Available                                                        |

<details><summary><h4>Details of available data from NAMEM</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### National Weather Service
**[National Weather Service](https://www.weather.gov/)** (NWS) is the official meteorological service of the United States and its territories.

| Feature                        | Detail                                                                                                   |
|--------------------------------|----------------------------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇺🇸 United States, 🇵🇷 Puerto Rico, 🇻🇮 U.S. Virgin Islands, 🇬🇺 Guam, 🇲🇵 Northern Mariana Islands |
| 📆 **Daily forecast**          | Up to 7 days                                                                                             |
| ⏱️ **Hourly forecast**         | Up to 7 days                                                                                             |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**                                         |
| 😶‍🌫️ **Air quality**         | Not available                                                                                            |
| 🤧 **Pollen**                  | Not available                                                                                            |
| ☔ **Precipitation nowcasting** | Not available                                                                                            |
| ⚠️ **Alerts**                  | Available                                                                                                |
| 📊 **Normals**                 | Not available: Users can add [NCEI](#national-centers-for-environmental-information) instead             |
| 🧭 **Address lookup**          | Available                                                                                                |

<details><summary><h4>Details of available data from NWS</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅ (SI)    | UV Index          | ❌         |
| Precipitation Probability | ✅ (T)     | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### PAGASA

**[Philippine Atmospheric, Geophysical and Astronomical Services Administration](https://www.pagasa.dost.gov.ph/)** (PAGASA) is the official meteorological service of the Philippines.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇵🇭 Philippines                                                 |
| 📆 **Daily forecast**          | Up to 5 days                                                     |
| ⏱️ **Hourly forecast**         | Up to 5 days                                                     |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Not available                                                    |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Not available                                                    |
| 📊 **Normals**                 | Not available                                                    |
| 🧭 **Address lookup**          | Not available                                                    |

<details><summary><h4>Details of available data from PAGASA</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Serviços Meteorológicos e Geofísicos

**[Direcção dos Serviços Meteorológicos e Geofísicos](https://www.smg.gov.mo/)** (SMG) is the official meteorological service of Macao.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇲🇴 Macao                                                       |
| 📆 **Daily forecast**          | Up to 7 days                                                     |
| ⏱️ **Hourly forecast**         | Up to 2 days                                                     |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Available: current observation                                   |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Available in English, Traditional Chinese, and Portuguese        |
| 📊 **Normals**                 | Available                                                        |
| 🧭 **Address lookup**          | Not available                                                    |

<details><summary><h4>Details of available data from SMG</h4></summary>

| Data                      | Available   | Data              | Available   |
|---------------------------|-------------|-------------------|-------------|
| Weather Condition         | ✅           | Humidity          | ✅           |
| Temperature               | ✅           | Dew Point         | ✅           |
| Precipitation             | ❌           | UV Index          | ✅ (Current) |
| Precipitation Probability | ❌           | Sunshine Duration | ❌           |
| Precipitation Duration    | ❌           | Cloud Cover       | ❌           |
| Wind                      | ✅           | Visibility        | ❌           |
| Pressure                  | ✅ (Current) | Ceiling           | ❌           |
</details>

### Servizio Meteo AM
**[Servizio Meteo dell’Aeronautica Militare](https://www.meteoam.it/)** (Meteo AM) is the official meteorological service of Italy, San Marino, and Vatican City.

| Feature                        | Detail                                                                                                                  |
|--------------------------------|-------------------------------------------------------------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇮🇹 Italy, 🇸🇲 San Marino, 🇻🇦 Vatican City, and 🌐 Worldwide (some features may not be available for all locations) |
| 📆 **Daily forecast**          | Up to 5 days                                                                                                            |
| ⏱️ **Hourly forecast**         | Up to 5 days                                                                                                            |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source**                                                        |
| 😶‍🌫️ **Air quality**         | Not available                                                                                                           |
| 🤧 **Pollen**                  | Not available                                                                                                           |
| ☔ **Precipitation nowcasting** | Not available                                                                                                           |
| ⚠️ **Alerts**                  | Not available                                                                                                           |
| 📊 **Normals**                 | Not available                                                                                                           |
| 🧭 **Address lookup**          | Available                                                                                                               |

<details><summary><h4>Details of available data from Meteo AM</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ❌         |
| Precipitation             | ❌         | UV Index          | ❌         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ❌         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### SMHI
**[Sveriges meteorologiska och hydrologiska institut](https://www.smhi.se/)** (SMHI) is the official meteorological service of Sweden.

| Feature                        | Detail                                                   |
|--------------------------------|----------------------------------------------------------|
| 🗺️ **Coverage**               | 🇸🇪 Sweden                                              |
| 📆 **Daily forecast**          | Up to 15 days                                            |
| ⏱️ **Hourly forecast**         | Up to 15 days                                            |
| ▶️ **Current observation**     | Not available: will show hourly forecast data            |
| 😶‍🌫️ **Air quality**         | Not available                                            |
| 🤧 **Pollen**                  | Not available                                            |
| ☔ **Precipitation nowcasting** | Not available                                            |
| ⚠️ **Alerts**                  | Not available                                            |
| 📊 **Normals**                 | Not available                                            |
| 🧭 **Address lookup**          | Not available                                            |

<details><summary><h4>Details of available data from SMHI</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ✅         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ❌         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

### Veðurstofa Íslands
**[Veðurstofa Íslands](https://gottvedur.is/)** is the official meteorological service of Iceland.

| Feature                        | Detail                                                           |
|--------------------------------|------------------------------------------------------------------|
| 🗺️ **Coverage**               | 🇮🇸 Iceland                                                     |
| 📆 **Daily forecast**          | Up to 7 days                                                     |
| ⏱️ **Hourly forecast**         | Up to 7 days                                                     |
| ▶️ **Current observation**     | Available: can complement another source as a **Current Source** |
| 😶‍🌫️ **Air quality**         | Not available                                                    |
| 🤧 **Pollen**                  | Not available                                                    |
| ☔ **Precipitation nowcasting** | Not available                                                    |
| ⚠️ **Alerts**                  | Available                                                        |
| 📊 **Normals**                 | Not available                                                    |
| 🧭 **Address lookup**          | Available                                                        |

<details><summary><h4>Details of available data from Veðurstofa Íslands</h4></summary>

| Data                      | Available | Data              | Available |
|---------------------------|-----------|-------------------|-----------|
| Weather Condition         | ✅         | Humidity          | ✅         |
| Temperature               | ✅         | Dew Point         | ✅         |
| Precipitation             | ✅         | UV Index          | ❌         |
| Precipitation Probability | ❌         | Sunshine Duration | ❌         |
| Precipitation Duration    | ❌         | Cloud Cover       | ✅         |
| Wind                      | ✅         | Visibility        | ✅         |
| Pressure                  | ✅         | Ceiling           | ❌         |
</details>

## Secondary sources

### Android
**Android** can provide on some devices the address lookup feature. It uses the native Geocoder APIs. However, a backend for this geocoder is necessary for this to work.
Google Play Services usually provide this backend. Some OS with only a partial subset of Google Play Services features, such as GrapheneOS, don’t have a backend implementation.

This source doesn’t provide timezone support, so Breezy Weather will fallback to device’s timezone.

### ATMO
ATMO sources can be added as an **Air Quality** source for some regions of France.

- **[Atmo Auvergne-Rhône-Alpes](https://www.atmo-auvergnerhonealpes.fr/)** provides air quality information for the French region of Auvergne-Rhône-Alpes.
- **[ATMO GrandEst](https://www.atmo-grandest.eu/)** provides air quality information for the French region of Grand Est.
- **[Atmo Hauts-de-France](https://www.atmo-hdf.fr/)** provides air quality information for the French region of Hauts-de-France.
- **[AtmoSud](https://www.atmosud.org/)** provides air quality information for the French region of Provence-Alpes-Côte d’Azur.

### Atmo France
**[Atmo France](https://www.atmo-france.org/)** can be added as a **Pollen** source for France. Pollen concentration is calculated from Copernicus data.

<details><summary><h4>Details of available pollens from Atmo France</h4></summary>

| Pollen               | Availability                        |
|----------------------|-------------------------------------|
| Alder (Aulne)        | January to June                     |
| Birch (Bouleau)      | March to June                       |
| Olive tree (Olivier) | April to June                       |
| Grass (Graminées)    | March to August (peak in June-July) |
| Mugwort (Armoise)    | June to October                     |
| Ragweed (Ambroisie)  | June to October (as early as April) |
</details>

### ClimWeb
**[ClimWeb](https://github.com/wmo-raf/climweb)** is an open source content management system developed by WMO Africa for 17 of its member states:

| Country/Territory                 | Agency                                     |
|-----------------------------------|--------------------------------------------|
| 🇧🇯 Benin                        | [Météo Benin](http://www.meteobenin.bj/)   |
| 🇧🇫 Burkina Faso                 | [ANAM-BF](https://www.meteoburkina.bf/)    |
| 🇧🇮 Burundi                      | [IGEBU](https://www.igebu.bi/)             |
| 🇹🇩 Chad                         | [Météo Tchad](https://www.meteotchad.org/) |
| 🇨🇩 Democratic Republic of Congo | [Mettelsat](https://www.meteordcongo.cd/)  |
| 🇪🇹 Ethiopia                     | [EMI](https://www.ethiomet.gov.et/)        |
| 🇬🇲 Gambia                       | [DWR](https://meteogambia.org/)            |
| 🇬🇭 Ghana                        | [GMet](https://www.meteo.gov.gh/)          |
| 🇬🇼 Guinea-Bissau                | [INM](https://www.meteoguinebissau.org/)   |
| 🇲🇼 Malawi                       | [DCCMS](https://www.metmalawi.gov.mw/)     |
| 🇲🇱 Mali                         | [Mali-Météo](https://malimeteo.ml/)        |
| 🇳🇪 Niger                        | [DMN](https://www.niger-meteo.ne/)         |
| 🇸🇨 Seychelles                   | [SMA](https://www.meteo.gov.sc/)           |
| 🇸🇸 South Sudan                  | [SSMS](https://meteosouthsudan.com.ss/)    |
| 🇸🇩 Sudan                        | [SMA](https://meteosudan.sd/)              |
| 🇹🇬 Togo                         | [Météo Togo](https://www.anamet-togo.com/) |
| 🇿🇼 Zimbabwe                     | [MSD](https://www.weatherzw.org.zw/)       |

These sources can be added as an **Alert** and **Temperature normals** source for their respective countries.

### EKUK
**[Eesti Keskkonnauuringute Keskus](https://www.ohuseire.ee/)** (EKUK) can be added as an **Air quality** and **Pollen** (later this year) source for Estonia.

### Environmental Protection Department
**[Environmental Protection Department](https://www.aqhi.gov.hk/)** can be added as an **Air quality** source for Hong Kong.

### FOSS Public Alert Server
> The FOSS Public Alert Server project is currently in early testing.

**[FOSS Public Alert Server](https://invent.kde.org/webapps/foss-public-alert-server/)** is an open source server that can be added as an **Alert** source worldwide.

### GeoNames
> 🔐 **This source requires an API key.** [Register here](https://www.geonames.org/login)

**[GeoNames](https://www.geonames.org/)** provides multilingual search for place names of more than 11 million locations worldwide. This source can be enabled as a **Search** source after adding your API key.

### 高德地图 (Amap)
> 🔐 **This source requires an API key.** [Register here](https://lbs.amap.com/dev/id/choose)

**[高德地图](https://www.amap.com/)** (Amap) provides keyword search for places located in China, including in Hong Kong and Macau. This source can be enabled as a **Search** source after adding your Web service API key.

### National Center for Disaster Reduction
**[National Science & Technology Center for Disaster Reduction](https://www.ncdr.nat.gov.tw/)** (NCDR) can be added as an **Alert** source for Taiwan.

### National Centers for Environmental Information
> NCEI is available for saved locations for the time being. It will be made available to current location in a future release.

**[National Centers for Environmental Information](https://www.ncei.noaa.gov/)** (NCEI) provides Global Summary of the Month (GSOM), a global climatological database that can be added as a **Temperature normals** source worldwide.

### National Land Survey and Mapping Center
**[National Land Survey and Mapping Center](https://www.nlsc.gov.tw/)** (NLSC) can be added as an **Address lookup** source for Taiwan.

### Nominatim
**[Nominatim](https://nominatim.org/)** can provide the address lookup feature, using OpenStreetMap data.

### Recosanté
> **April 2025 update:** Recosanté is temporarily not producing any data

**[Recosanté](https://recosante.beta.gouv.fr/)** can be added as a **Pollen** source for France. Only a pollen level is available, and not the concentration. Since it is sourcing its info from Atmo France which has concentration available, it’s best to use Atmo France source directly whenever possible.

### WMO Severe Weather
The **[WMO Severe Weather Information Centre](https://severeweather.wmo.int/)** is World Meteorological Organisation’s central repository of current and upcoming weather warnings from more than 130 countries and territories worldwide. This source can be added as an **Alert** source, which is particularly useful if the selected national source for your location does not provide Alert information.
