document.addEventListener('DOMContentLoaded', function() {
    const radiusButtons = document.querySelectorAll('.radius-button');

    radiusButtons.forEach(button => {
        button.addEventListener('click', function() {
            radiusButtons.forEach(btn => btn.classList.remove('active'));
            this.classList.add('active');
        });
    });
});


document.getElementById('valForm').addEventListener('submit', function (e) {
    e.preventDefault();
    let xRadio = document.querySelector('input[name="x"]:checked');
    let yInput = document.getElementById('y-input');
    let rButton = document.querySelector('.radius-button.active');

    if (validate(xRadio, yInput, rButton)) {
        send(xRadio.value, yInput.value, rButton.value);
    }
});

function send(xRadio, yInput, rButton) {
    const data = JSON.stringify({x:xRadio, y: yInput, r: rButton});
    console.log(data);
    fetch('/fcgi-bin/', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        body: data
    })
        .then(response => {
            response.json().then(result => {
                console.log('response accepted');
                saveResponseToLocalStorage(result);
                showResponse(result);
            }).catch(error => console.error('Error:', error));
        })
}

function getResponsesFromLocalStorage() {
    let data = localStorage.getItem("data")
    if (data == null) {
        data = '[]'
    }
    const obj = JSON.parse(data)
    return Object.keys(obj).map((key) => obj[key]);//
}

function saveResponseToLocalStorage(response) {
    let responses = getResponsesFromLocalStorage()
    responses.push(response)
    localStorage.setItem("data", JSON.stringify(responses))
}

function showResponse(response) {
    const resultBody = document.getElementById('result_table');
    const newRow = document.createElement('tr');

    newRow.innerHTML = `
            <td>${response.x}</td>
            <td>${response.y}</td>
            <td>${response.r}</td>
            <td>${response.result !== undefined ? (response.result ? 'попадал' : 'осечка') : 'undefined'}</td>
            <td>${response.currentTime !== undefined ? response.currentTime : 'undefined'}</td>
            <td>${response.executionTime !== undefined ? response.executionTime : 'undefined'}</td>
            `;

    resultBody.appendChild(newRow);
}

function showError(element, message) {
    const errorElement = document.createElement('div');
    errorElement.classList.add('error-message');
    errorElement.textContent = message;
    errorElement.style.color = 'red';
    errorElement.style.fontSize = '13px';
    errorElement.style.textAlign = 'center';
    element.parentNode.insertBefore(errorElement, element.nextSibling);
    setTimeout(function () {
        errorElement.remove();
    }, 3000);
}

function validate(xRadio, yInput, rButton) {

    if (!xRadio) {
        showError(document.getElementById("x_fieldset"), "Необходимо указать значение координаты X :(");
        return false;
    }

    if (yInput === null) {
        showError(yInput, "Необходимо выбрать значение координаты Y :(");
        return false;
    }
    if (!/^-?\d+(\.\d+)?$/.test(yInput.value) || yInput.value <= -3 || yInput.value >= 3) {
        showError(yInput, "Необходимо ввести валидное значение Y от -3 до 3 :(");
        console.warn("Invalid X value:", yInput.value);
        return false;
    }


    if (!rButton) {
        showError(document.querySelector('.radius-buttons'), "Необходимо выбрать радиус R");
        return false;
    }

    return true;
}

window.onload = () => { //когда окно браузера полностью загрузится надовыполнить эту стрелочную функцию
    let data = getResponsesFromLocalStorage();

    for (let i = 0; i < data.length; i++) {
        console.log(data[i])
        showResponse(data[i]);
    }
}