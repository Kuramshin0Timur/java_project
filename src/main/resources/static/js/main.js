// Основной JavaScript файл

document.addEventListener('DOMContentLoaded', function () {

    // Автосохранение прогресса чтения
    const saveProgress = () => {
        const bookId = document.getElementById('bookId')?.value;
        const currentPage = document.getElementById('currentPage')?.value;

        if (bookId && currentPage) {
            fetch(`/reader/progress/${bookId}?page=${currentPage}`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                }
            })
                .then(response => response.json())
                .then(data => {
                    if (data.status === 'success') {
                        console.log('Прогресс сохранен:', data.percentage + '%');
                    }
                })
                .catch(error => console.error('Ошибка сохранения:', error));
        }
    };

    // Автосохранение каждые 30 секунд
    setInterval(saveProgress, 30000);

    // Предзагрузка следующей страницы
    const preloadNextPage = () => {
        const nextPageLink = document.querySelector('.next-page');
        if (nextPageLink) {
            const nextPageUrl = nextPageLink.href;
            fetch(nextPageUrl)
                .then(response => response.text())
                .then(html => {
                    // Кэшируем следующую страницу
                    sessionStorage.setItem('nextPage', html);
                });
        }
    };

    // Поиск с автодополнением
    const searchInput = document.querySelector('input[name="q"]');
    if (searchInput) {
        let timeoutId;
        searchInput.addEventListener('input', function (e) {
            clearTimeout(timeoutId);
            timeoutId = setTimeout(() => {
                const query = e.target.value;
                if (query.length > 2) {
                    fetch(`/api/v1/search/suggest?q=${encodeURIComponent(query)}`)
                        .then(response => response.json())
                        .then(suggestions => {
                            // Отображаем подсказки
                            showSuggestions(suggestions);
                        });
                }
            }, 300);
        });
    }

    // Переключение темной темы
    const themeToggle = document.getElementById('themeToggle');
    if (themeToggle) {
        themeToggle.addEventListener('click', () => {
            document.body.classList.toggle('dark-theme');
            localStorage.setItem('theme',
                document.body.classList.contains('dark-theme') ? 'dark' : 'light'
            );
        });

        // Восстановление темы
        const savedTheme = localStorage.getItem('theme');
        if (savedTheme === 'dark') {
            document.body.classList.add('dark-theme');
        }
    }

    // Валидация форм
    const forms = document.querySelectorAll('form[novalidate]');
    forms.forEach(form => {
        form.addEventListener('submit', function (e) {
            if (!this.checkValidity()) {
                e.preventDefault();
                e.stopPropagation();

                // Показываем ошибки
                const inputs = this.querySelectorAll('input[required]');
                inputs.forEach(input => {
                    if (!input.value.trim()) {
                        input.classList.add('is-invalid');
                        const errorDiv = document.createElement('div');
                        errorDiv.className = 'invalid-feedback';
                        errorDiv.textContent = 'Это поле обязательно для заполнения';
                        input.parentNode.appendChild(errorDiv);
                    }
                });
            }
        });
    });

    // Отображение подсказок для поиска
    function showSuggestions(suggestions) {
        const suggestionsDiv = document.getElementById('search-suggestions');
        if (!suggestionsDiv) return;

        if (suggestions.length === 0) {
            suggestionsDiv.style.display = 'none';
            return;
        }

        suggestionsDiv.innerHTML = suggestions.map(suggestion =>
            `<div class="suggestion-item">${suggestion}</div>`
        ).join('');
        suggestionsDiv.style.display = 'block';
    }

    // Закрытие подсказок при клике вне поля
    document.addEventListener('click', function (e) {
        if (!e.target.closest('.search-box')) {
            const suggestionsDiv = document.getElementById('search-suggestions');
            if (suggestionsDiv) {
                suggestionsDiv.style.display = 'none';
            }
        }
    });
});