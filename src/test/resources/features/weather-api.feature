Feature: Проверка данных о текущей погоде в Weather API

  Scenario: Получение текущей погоды для четырех городов
    Given сервис погоды эмулирован через WireMock
    When я запрашиваю текущую погоду для выбранных городов
      | London |
      | Berlin |
      | Tokyo  |
      | Sydney |
    Then данные о текущей погоде по этим городам должны совпадать с ожидаемыми

  Scenario: Получение ошибок для некорректных запросов
    Given сервис погоды эмулирован через WireMock
    When я отправляю запросы, которые должны вернуть ошибки
      | case                | path             | key                 | q        |
      | missing-api-key     | /v1/current.json |                     | London   |
      | missing-query       | /v1/current.json | valid-weather-key   |          |
      | invalid-api-key     | /v1/current.json | invalid-weather-key | London   |
      | disabled-api-key    | /v1/current.json | disabled-weather-key | London  |
    Then полученные ошибки должны совпадать с ожидаемыми
